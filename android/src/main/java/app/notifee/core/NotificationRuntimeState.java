package app.notifee.core;

import androidx.annotation.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;

import app.notifee.core.model.NotificationModel;

public final class NotificationRuntimeState {

    private NotificationRuntimeState() {}

    private static final AtomicBoolean APP_IN_FOREGROUND = new AtomicBoolean(true);
    private static final AtomicBoolean PLAYBACK_ACTIVE = new AtomicBoolean(false);
    private static final AtomicBoolean PIP_ENABLED = new AtomicBoolean(false);
    private static final AtomicBoolean NOTIFICATION_SCHEDULED = new AtomicBoolean(false);

    @Nullable
    private static NotificationModel notification;

    public static boolean isAppInForeground() {
        return APP_IN_FOREGROUND.get();
    }

    public static void setAppInForeground(boolean value) {
        APP_IN_FOREGROUND.set(value);
    }

    public static boolean isPlaybackActive() {
        return PLAYBACK_ACTIVE.get();
    }

    public static void setPlaybackActive(boolean value) {
        PLAYBACK_ACTIVE.set(value);
    }

    public static boolean isPipEnabled() {
        return PIP_ENABLED.get();
    }

    public static void setPipEnabled(boolean value) {
        PIP_ENABLED.set(value);
    }

    public static boolean isNotificationScheduled() {
        return NOTIFICATION_SCHEDULED.get();
    }

    public static void setNotificationScheduled(boolean value) {
        NOTIFICATION_SCHEDULED.set(value);
    }

    public static void setNotification(@Nullable NotificationModel model) {
        notification = model;
    }

    @Nullable
    public static NotificationModel getNotification() {
        return notification;
    }

    public static void clear() {
        PLAYBACK_ACTIVE.set(false);
        PIP_ENABLED.set(false);
        NOTIFICATION_SCHEDULED.set(false);
        notification = null;
    }
}
