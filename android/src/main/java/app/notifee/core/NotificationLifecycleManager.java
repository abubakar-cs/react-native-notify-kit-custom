package app.notifee.core;

import android.content.Context;
import android.content.Intent;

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

    /**
     * Kept for API compatibility. Not used: the reminder must be posted the moment the app leaves
     * the foreground. Any delay lets JS clear the state first, or lets Android kill the process
     * (app swiped from recents) before the notification is posted.
     */
    public synchronized void setBackgroundNotificationDelay(long delay) {
        backgroundNotificationDelay = Math.max(delay, 500);
    }

    /**
     * Foreground          -> reset, so the next background shows the reminder again
     * Background + PiP    -> wait (the video is still on screen)
     * Background, no PiP  -> show the reminder now (once per background session)
     */
    private void evaluate() {

      Logger.d(TAG,
        "evaluate() foreground=" + appInForeground +
          " pip=" + pipEnabled);

      if (appInForeground) {
        return;
      }

      if (pipEnabled) {
        Logger.d(TAG, "Waiting because PiP is active");
        return;
      }

      if (reminderShown) {
        return;
      }

      reminderShown = showReminder();
    }

    /**
     * App swiped away from recents. Normally the reminder was already posted when the app went to
     * the background; this covers the cases where it wasn't (e.g. PiP was active).
     */
    public synchronized void onTaskRemoved() {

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
