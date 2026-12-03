package app.notifee.core;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import app.notifee.core.model.ContinueWatchingState;

/**
 * Central lifecycle manager for NotifyKit.
 *
 * Responsibilities:
 *  - Track app foreground/background state.
 *  - Track Picture-in-Picture state.
 *  - Start/stop TaskRemovedService.
 *  - Notify listeners when app moves to foreground/background.
 *
 * It DOES NOT:
 *  - Display notifications.
 *  - Schedule alarms.
 *  - Read/write notification state.
 *
 * Those responsibilities belong to NotificationManager / AlarmManager.
 */
public final class NotificationLifecycleManager
    implements NotificationLifecycle.LifecycleListener {

    private static final String TAG = "NotificationLifecycle";

    private static NotificationLifecycleManager instance;

    private boolean initialized = false;
    private boolean appInForeground = true;
    private boolean pipEnabled = false;
    private boolean taskRemovedServiceStarted = false;
    private long backgroundNotificationDelay = 2500;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable showReminderRunnable = this::onBackgroundDelayElapsed;
    private boolean reminderPending = false;
    /** Reminder already shown during this background session (avoid re-alerting on task removal). */
    private boolean reminderShown = false;
    /** State loaded from disk at process start, i.e. from an earlier session. */
    private boolean stateRestoredFromDisk = false;

    private NotificationLifecycleManager() {}

    public static synchronized NotificationLifecycleManager getInstance() {
        if (instance == null) {
            instance = new NotificationLifecycleManager();
        }

        return instance;
    }

    /**
     * Must be called once during library initialization.
     */
    public synchronized void initialize() {
        if (initialized) {
            return;
        }

        NotificationLifecycle.addLifecycleListener(this);
        startTaskRemovedService();

        ContinueWatchingState saved = NotificationStateStore.load();

        if (saved != null) {
            NotificationStateManager
                .getInstance()
                .updateState(saved);
            // From an earlier launch: never shown (the user may not be watching anything now).
            // Fresh state from JS (onPlaybackStateUpdated) replaces it.
            stateRestoredFromDisk = true;
        }

        initialized = true;
    }

    public synchronized void destroy() {

        stopTaskRemovedService();

        NotificationLifecycle.removeLifecycleListener(this);

        initialized = false;
    }

    /**
     * Current foreground state.
     */
    public boolean isAppInForeground() {
        return appInForeground;
    }

    /**
     * Current PiP state.
     */
    public boolean isPipEnabled() {
        return pipEnabled;
    }

    /**
     * Called from JS whenever PiP changes.
     */
    public synchronized void setPipEnabled(boolean enabled) {

        Logger.d(TAG, "PiP changed : " + enabled);

        pipEnabled = enabled;

        evaluate();
    }

    @Override
    public synchronized void onAppForeground() {

        Logger.d(TAG, "App moved to foreground");

        appInForeground = true;
        reminderShown = false;

        evaluate();
    }

    @Override
    public synchronized void onAppBackground() {

        Logger.d(TAG, "App moved to background");

        appInForeground = false;
        
        evaluate();
    }

    /** JS sent or cleared the Continue Watching state in this process. */
    public synchronized void onPlaybackStateUpdated() {
        stateRestoredFromDisk = false;
    }

    private boolean showReminder() {
        if (stateRestoredFromDisk) {
            Logger.d(TAG, "Skip reminder: state is from an earlier launch");
            return false;
        }
        return NotificationBackgroundController.getInstance().triggerNotificationIfPossible();
    }

    public synchronized void setBackgroundNotificationDelay(long delay) {
        backgroundNotificationDelay = Math.max(delay, 500);
    }
    /**
     * Evaluates lifecycle state and performs required actions.
     *
     * Current rules:
     *
     * Foreground
     *      -> cancel delayed notification
     *
     * Background + PiP
     *      -> wait
     *
     * Background + No PiP
     *      -> schedule delayed notification
     */
    private void evaluate() {

      Logger.d(TAG,
        "evaluate() foreground=" + appInForeground +
          " pip=" + pipEnabled);

      if (appInForeground || pipEnabled) {
        if (pipEnabled) {
          Logger.d(TAG, "Waiting because PiP is active");
        }
        cancelPendingReminder();
        return;
      }

      if (reminderPending || reminderShown) {
        return;
      }

      reminderPending = true;
      mainHandler.postDelayed(showReminderRunnable, backgroundNotificationDelay);
      Logger.d(TAG, "Reminder scheduled in " + backgroundNotificationDelay + "ms");
    }

    private synchronized void onBackgroundDelayElapsed() {

      reminderPending = false;

      if (appInForeground || pipEnabled || reminderShown) {
        return;
      }

      reminderShown = showReminder();
    }

    private void cancelPendingReminder() {

      if (!reminderPending) {
        return;
      }

      mainHandler.removeCallbacks(showReminderRunnable);
      reminderPending = false;
      Logger.d(TAG, "Pending reminder cancelled");
    }

    /**
     * App swiped away from recents: the process is about to die, so the delayed reminder would
     * never run. Show it now unless it was already shown in this background session.
     */
    public synchronized void onTaskRemoved() {

      cancelPendingReminder();

      if (reminderShown) {
        return;
      }

      reminderShown = showReminder();
    }

    /**
     * Starts the service responsible for receiving
     * onTaskRemoved().
     */
    private synchronized void startTaskRemovedService() {

      if (taskRemovedServiceStarted) {
        return;
      }

      Context context = ContextHolder.getApplicationContext();

      if (context == null) {
        return;
      }

      Intent intent = new Intent(context, NotificationTaskRemovedService.class);

      try {
        context.startService(intent);

        taskRemovedServiceStarted = true;

        Logger.d(TAG, "TaskRemovedService started");

      } catch (RuntimeException e) {
        Logger.e(TAG, "Unable to start TaskRemovedService", e);
      }
    }

    /**
     * Stops TaskRemovedService.
     */
    private synchronized void stopTaskRemovedService() {

        if (!taskRemovedServiceStarted) {
            return;
        }

        Context context = ContextHolder.getApplicationContext();

        if (context == null) {
            return;
        }

        context.stopService( new Intent(context, NotificationTaskRemovedService.class));

        taskRemovedServiceStarted = false;

        Logger.d(TAG, "TaskRemovedService stopped");
    }
}
