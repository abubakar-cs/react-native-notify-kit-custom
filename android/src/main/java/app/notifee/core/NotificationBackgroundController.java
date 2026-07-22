package app.notifee.core;

import android.os.Bundle;

import androidx.annotation.NonNull;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import app.notifee.core.model.NotificationModel;

public final class NotificationBackgroundController
    implements NotificationLifecycle.LifecycleListener {

  private static final String TAG = "NotificationBackground";

  private static final NotificationBackgroundController INSTANCE =
      new NotificationBackgroundController();

  private NotificationBackgroundController() {}

  public static NotificationBackgroundController getInstance() {
    return INSTANCE;
  }

  public void initialize() {
    NotificationLifecycle.addLifecycleListener(this);
  }

  @Override
  public void onAppForeground() {
    Logger.d(TAG, "App entered foreground");

    NotificationRuntimeState.setAppInForeground(true);

    if (NotificationRuntimeState.isNotificationScheduled()) {
      cancelPendingNotification();
    }
  }

  @Override
  public void onAppBackground() {
    Logger.d(TAG, "App entered background");

    NotificationRuntimeState.setAppInForeground(false);

    evaluateBackgroundState();
  }

  /**
   * Called when React Native updates the playback state.
   */
  public void onPlaybackStateChanged(boolean playing) {
    NotificationRuntimeState.setPlaybackActive(playing);

    evaluateBackgroundState();
  }

  /**
   * Called when React Native updates PiP state.
   */
  public void onPipStateChanged(boolean enabled) {
    NotificationRuntimeState.setPipEnabled(enabled);

    evaluateBackgroundState();
  }

  /**
   * Called whenever JS provides a notification payload.
   */
  public void setNotification(@NonNull NotificationModel model) {
    NotificationRuntimeState.setNotification(model);
  }

  /**
   * Called from TaskService later.
   */
  public void onTaskRemoved() {

    Logger.d(TAG, "Task removed");

    if (!NotificationRuntimeState.isPlaybackActive()) {
      return;
    }

    NotificationModel model = NotificationRuntimeState.getNotification();

    if (model == null) {
      return;
    }
  }

  private void evaluateBackgroundState() {

    if (NotificationRuntimeState.isAppInForeground()) {
      Logger.d(TAG, "Skip scheduling: app is in foreground");
      return;
    }

    if (!NotificationRuntimeState.isPlaybackActive()) {
      Logger.d(TAG, "Skip scheduling: playback inactive");
      return;
    }

    if (NotificationRuntimeState.isPipEnabled()) {
      Logger.d(TAG, "Skip scheduling: PiP enabled");
      return;
    }

    if (NotificationRuntimeState.isNotificationScheduled()) {
      Logger.d(TAG, "Skip scheduling: already scheduled");
      return;
    }

    NotificationModel model = NotificationRuntimeState.getNotification();

    if (model == null) {
      Logger.d(TAG, "Skip scheduling: notification model is null");
      return;
    }

    Logger.d(TAG, "Scheduling background notification");

    NotificationRuntimeState.setNotificationScheduled(true);
  }

  private void displayNotification(NotificationModel model) {

    Logger.d(TAG, "Displaying Continue Watching notification");

    try {
      Logger.d(TAG, "Model = " + model.toBundle());

      Bundle androidBundle = model.toBundle().getBundle("android");

      Logger.d(TAG, "Android bundle = " + androidBundle);

      ListenableFuture<Void> future =
        NotificationManager.displayNotification(model, androidBundle);

      Futures.addCallback(
        future,
        new FutureCallback<Void>() {
          @Override
          public void onSuccess(Void unused) {
            Logger.d(TAG, "Notification displayed successfully");
          }

          @Override
          public void onFailure(Throwable t) {
            Logger.e(TAG, "Notification failed", t);
          }
        },
        MoreExecutors.directExecutor()
      );
    } catch (Exception e) {
      Logger.e(TAG, "Display failed", e);
    }
  }

  public synchronized void triggerNotificationIfPossible() {

    NotificationModel model =
      NotificationStateManager
        .getInstance()
        .getNotification();

    if (model == null) {
      Logger.d(TAG, "No notification available");
      return;
    }

    displayNotification(model);
  }

  private void cancelPendingNotification() {

    Logger.d(TAG, "Cancelling pending notification");

    NotificationRuntimeState.setNotificationScheduled(false);
  }
}
