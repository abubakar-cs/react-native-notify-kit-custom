package app.notifee.core.model;

import androidx.annotation.NonNull;

/**
 * Immutable playback information.
 */
public final class PlaybackState {

    private final long position;
    private final long duration;
    private final boolean playing;

    private PlaybackState(Builder builder) {
        position = builder.position;
        duration = builder.duration;
        playing = builder.playing;
    }

    public long getPosition() {
        return position;
    }

    public long getDuration() {
        return duration;
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean canNotify() {
        return playing
                && duration > 0
                && position > 0
                && position < duration;
    }

    public Builder buildUpon() {
        return new Builder()
                .setPosition(position)
                .setDuration(duration)
                .setPlaying(playing);
    }

    public static final class Builder {

        private long position;
        private long duration;
        private boolean playing;

        public Builder setPosition(long value) {
            position = value;
            return this;
        }

        public Builder setDuration(long value) {
            duration = value;
            return this;
        }

        public Builder setPlaying(boolean value) {
            playing = value;
            return this;
        }

        @NonNull
        public PlaybackState build() {
            return new PlaybackState(this);
        }
    }
}