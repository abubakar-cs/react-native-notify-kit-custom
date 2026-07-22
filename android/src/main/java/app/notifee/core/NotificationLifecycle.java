package app.notifee.core;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;


public class NotificationLifecycle
  implements Application.ActivityLifecycleCallbacks {

  public interface LifecycleListener {
    void onAppForeground();
    void onAppBackground();
    default void onActivityCreated(@NonNull Activity activity) {}
    default void onActivityResumed(@NonNull Activity activity) {}
    default void onActivityPaused(@NonNull Activity activity) {}
    default void onActivityDestroyed(@NonNull Activity activity) {}
  }
  private static int activityReferences = 0;
  private static boolean changingConfiguration = false;
  private static boolean foreground = false;
  @Nullable
  private static Activity currentActivity;
  private static final List<LifecycleListener> listeners = new CopyOnWriteArrayList<>();
  private static boolean registered = false;

  /**
   * Register lifecycle callbacks once.
   */
  public static void register() {
    if (registered) {
      return;
    }

    Context context = ContextHolder.getApplicationContext();

    if (context == null) {
      Logger.e("NotificationLifecycle", "Application context is null");
      return;
    }

    Application application = (Application) context.getApplicationContext();

    registered = true;

    NotificationLifecycle lifecycle = new NotificationLifecycle();

    application.registerActivityLifecycleCallbacks(lifecycle);

    Logger.d("NotificationLifecycle", "ActivityLifecycleCallbacks registered");

    NotificationBackgroundController.getInstance().initialize();
  }

  /**
   * Add lifecycle observer.
   */
  public static void addLifecycleListener(@NonNull LifecycleListener listener) {
    if (!listeners.contains(listener)) {
      listeners.add(listener);
    }
  }

  /**
   * Remove lifecycle observer.
   */
  public static void removeLifecycleListener(
    @NonNull LifecycleListener listener) {
    listeners.remove(listener);
  }

  public static boolean isAppInForeground() {
    return foreground;
  }

  @Nullable
  public static Activity getCurrentActivity() {
    return currentActivity;
  }

  @Override
  public void onActivityCreated(@NonNull Activity activity, Bundle savedInstanceState) {
    currentActivity = activity;
    for (LifecycleListener listener : listeners) {
      listener.onActivityCreated(activity);
    }
  }

  @Override
  public void onActivityStarted(@NonNull Activity activity) {
    currentActivity = activity;
    activityReferences++;

    if (!changingConfiguration && !foreground) {
      foreground = true;
      for (LifecycleListener listener : listeners) {
        listener.onAppForeground();
      }
    }
  }

  @Override
  public void onActivityResumed(@NonNull Activity activity) {
    currentActivity = activity;
    for (LifecycleListener listener : listeners) {
      listener.onActivityResumed(activity);
    }
  }

  @Override
  public void onActivityPaused(@NonNull Activity activity) {
    for (LifecycleListener listener : listeners) {
      listener.onActivityPaused(activity);
    }
  }

  @Override
  public void onActivityStopped(@NonNull Activity activity) {
    changingConfiguration = activity.isChangingConfigurations();

    if(activityReferences > 0){
      activityReferences--;
    }

    if(activityReferences == 0 && !changingConfiguration && foreground){
      foreground = false;
      for (LifecycleListener listener : listeners) {
        listener.onAppBackground();
      }
    }
  }

  @Override
  public void onActivityDestroyed(
    @NonNull Activity activity) {
    if(currentActivity == activity){
      currentActivity = null;
    }

    for (LifecycleListener listener : listeners) {
      listener.onActivityDestroyed(activity);
    }
  }

  @Override
  public void onActivitySaveInstanceState(
    @NonNull Activity activity,
    @NonNull Bundle outState) {
  }
}
