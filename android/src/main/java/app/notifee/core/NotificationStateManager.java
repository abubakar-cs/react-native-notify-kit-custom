package app.notifee.core;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import app.notifee.core.model.ContinueWatchingState;
import app.notifee.core.model.NotificationModel;
import app.notifee.core.model.PlaybackState;

/**
 * Thread-safe holder for the current Continue Watching session.
 */
public final class NotificationStateManager {

    private static final String TAG = "NotificationState";

    private static NotificationStateManager instance;

    @Nullable
    private ContinueWatchingState state;

    private NotificationStateManager() {}

    public static synchronized NotificationStateManager getInstance() {

        if (instance == null) {
            instance = new NotificationStateManager();
        }

        return instance;
    }

    public synchronized void updateState( @NonNull ContinueWatchingState state) {

        this.state = state;

        NotificationStateStore.save(state);

        Logger.d(TAG, "ContinueWatchingState updated");
    }

    private synchronized void persist() {

        if (state != null) {
            NotificationStateStore.save(state);
        }
    }

    @Nullable
    public synchronized ContinueWatchingState getState() {
        return state;
    }

    @Nullable
    public synchronized NotificationModel getNotification() {

        return state == null
                ? null
                : state.getNotification();
    }

    @Nullable
    public synchronized PlaybackState getPlayback() {

        return state == null
                ? null
                : state.getPlayback();
    }

    public synchronized boolean hasState() {
        return state != null;
    }

    public synchronized boolean canNotify() {
        return state != null && state.canNotify();
    }

    public synchronized void clear() {

        state = null;

        NotificationStateStore.clear();

        Logger.d(TAG, "ContinueWatchingState cleared");
    }

    public synchronized void updatePlayback(
            @NonNull PlaybackState playback) {

        if (state == null) {
            return;
        }

        state = state.buildUpon()
                .setPlayback(playback)
                .build();

        persist();
    }

  public synchronized void updatePlaybackState(@NonNull Bundle bundle) {

    Bundle notificationBundle = bundle.getBundle("notification");

    if (notificationBundle == null) {
      Logger.e(TAG, "notification bundle missing");
      return;
    }

    ContinueWatchingState newState =
      ContinueWatchingState.fromBundle(notificationBundle);

    updateState(newState);
  }

    public synchronized void updatePosition(long position) {

        if (state == null || state.getPlayback() == null) {
            return;
        }

        PlaybackState playback =
                state.getPlayback()
                        .buildUpon()
                        .setPosition(position)
                        .build();

        updatePlayback(playback);
    }

    public synchronized void updateDuration(long duration) {

        if (state == null || state.getPlayback() == null) {
            return;
        }

        PlaybackState playback =
                state.getPlayback()
                        .buildUpon()
                        .setDuration(duration)
                        .build();

        updatePlayback(playback);
    }

    public synchronized void updatePlaying(boolean playing) {

        if (state == null || state.getPlayback() == null) {
            return;
        }

        PlaybackState playback =
                state.getPlayback()
                        .buildUpon()
                        .setPlaying(playing)
                        .build();

        updatePlayback(playback);
    }
}
