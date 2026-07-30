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

        evaluate();
    }

    @Override
    public synchronized void onAppBackground() {

        Logger.d(TAG, "App moved to background");

        appInForeground = false;
        
        evaluate();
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

      if (appInForeground) {
        return;
      }

      if (pipEnabled) {
        Logger.d(TAG, "Waiting because PiP is active");
        return;
      }

      NotificationBackgroundController
        .getInstance()
        .triggerNotificationIfPossible();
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
