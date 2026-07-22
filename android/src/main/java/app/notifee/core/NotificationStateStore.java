package app.notifee.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import app.notifee.core.model.ContinueWatchingState;
import app.notifee.core.model.NotificationModel;
import app.notifee.core.model.PlaybackState;

/**
 * Persists the Continue Watching session.
 *
 * This allows NotifyKit to recover the latest notification
 * even after the JS runtime or Android process has died.
 */
public final class NotificationStateStore {

    private static final String PREFS = "notifykit_state";

    private static final String KEY_NOTIFICATION = "notification";

    private static final String KEY_POSITION = "position";
    private static final String KEY_DURATION = "duration";
    private static final String KEY_PLAYING = "playing";

    private NotificationStateStore() {}

    private static SharedPreferences prefs() {

        return ContextHolder
                .getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Save the current state.
     */
    public static synchronized void save(
            @NonNull ContinueWatchingState state) {

        SharedPreferences.Editor editor = prefs().edit();

        //-----------------------------------------
        // Notification Bundle
        //-----------------------------------------

        Bundle bundle = state.getNotificationBundle();

        if (bundle != null) {

            Preferences.setBundle(
                    editor,
                    KEY_NOTIFICATION,
                    bundle);
        }

        //-----------------------------------------
        // Playback
        //-----------------------------------------

        PlaybackState playback = state.getPlayback();

        if (playback != null) {

            editor.putLong(KEY_POSITION, playback.getPosition());

            editor.putLong(KEY_DURATION, playback.getDuration());

            editor.putBoolean(KEY_PLAYING, playback.isPlaying());
        }

        editor.apply();
    }

    /**
     * Restore previously saved state.
     */
    @Nullable
    public static synchronized ContinueWatchingState load() {

        SharedPreferences prefs = prefs();

        Bundle notificationBundle =
                Preferences.getBundle(
                        prefs,
                        KEY_NOTIFICATION);

        if (notificationBundle == null) {
            return null;
        }

        NotificationModel notification =
                NotificationModel.fromBundle(notificationBundle);

        PlaybackState playback =
                new PlaybackState.Builder()
                        .setPosition(
                                prefs.getLong(KEY_POSITION, 0))
                        .setDuration(
                                prefs.getLong(KEY_DURATION, 0))
                        .setPlaying(
                                prefs.getBoolean(KEY_PLAYING, false))
                        .build();

        return new ContinueWatchingState.Builder()
                .setNotification(notification)
                .setNotificationBundle(notificationBundle)
                .setPlayback(playback)
                .build();
    }

    /**
     * Remove persisted state.
     */
    public static synchronized void clear() {

        prefs()
                .edit()
                .clear()
                .apply();
    }
}