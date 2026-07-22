package app.notifee.core;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import androidx.annotation.Nullable;

public class NotificationTaskRemovedService extends Service {

    private static final String TAG = "NotificationTaskService";

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * Start as a sticky service so Android recreates it if needed.
     * This service is lightweight and exists only to receive
     * onTaskRemoved() callbacks.
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Logger.d(TAG, "TaskRemovedService started");
        return START_STICKY;
    }

    /**
     * Called when the user removes the app from Recent Apps.
     *
     * NOTE:
     * This is NOT invoked when the user force-stops the application.
     * Android intentionally prevents any code execution after a force stop.
     */
    @Override
    public void onTaskRemoved(Intent rootIntent) {

        Logger.d(TAG, "App removed from recent apps.");

        NotificationBackgroundController
                .getInstance()
                .onTaskRemoved();

        stopSelf();
    }

    @Override
    public void onDestroy() {
        Logger.d(TAG, "TaskRemovedService destroyed");
        super.onDestroy();
    }
}