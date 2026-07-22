package app.notifee.core.model;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Complete Continue Watching session.
 *
 * Holds:
 * - Notification configuration
 * - Playback state
 * - Original JS bundle
 *
 * This is the object owned by NotificationStateManager.
 */
public final class ContinueWatchingState {

    @Nullable
    private final NotificationModel notification;

    @Nullable
    private final Bundle notificationBundle;

    @Nullable
    private final PlaybackState playback;

    private ContinueWatchingState(Builder builder) {

        notification = builder.notification;
        notificationBundle = builder.notificationBundle;
        playback = builder.playback;
    }

  @Nullable
  public static ContinueWatchingState fromBundle(@Nullable Bundle bundle) {
    if (bundle == null) {
      return null;
    }

    NotificationModel notification =
      NotificationModel.fromBundle(bundle);

    return new Builder()
      .setNotification(notification)
      .setNotificationBundle(bundle)
      .build();
  }

    @Nullable
    public NotificationModel getNotification() {
        return notification;
    }

    @Nullable
    public Bundle getNotificationBundle() {
        return notificationBundle;
    }

    @Nullable
    public PlaybackState getPlayback() {
        return playback;
    }

    public boolean canNotify() {

        return notification != null
                && playback != null
                && playback.canNotify();
    }

    public Builder buildUpon() {

        return new Builder()
                .setNotification(notification)
                .setNotificationBundle(notificationBundle)
                .setPlayback(playback);
    }

    public static final class Builder {

        private NotificationModel notification;

        private Bundle notificationBundle;

        private PlaybackState playback;

        public Builder setNotification(NotificationModel value) {
            notification = value;
            return this;
        }

        public Builder setNotificationBundle(Bundle value) {
            notificationBundle = value;
            return this;
        }

        public Builder setPlayback(PlaybackState value) {
            playback = value;
            return this;
        }

        @NonNull
        public ContinueWatchingState build() {
            return new ContinueWatchingState(this);
        }
    }
}
