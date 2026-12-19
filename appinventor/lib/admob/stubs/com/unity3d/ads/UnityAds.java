package com.unity3d.ads;

public final class UnityAds {
  public enum UnityAdsInitializationError { INTERNAL_ERROR, INVALID_ARGUMENT, AD_BLOCKER_DETECTED }
  public enum UnityAdsLoadError { INITIALIZE_FAILED, INTERNAL_ERROR, INVALID_ARGUMENT, NO_FILL, TIMEOUT }
  public enum UnityAdsShowError { NOT_INITIALIZED, NOT_READY, VIDEO_PLAYER_ERROR, INVALID_ARGUMENT,
    NO_CONNECTION, ALREADY_SHOWING, INTERNAL_ERROR, TIMEOUT, EXPIRED }
  public enum UnityAdsShowCompletionState { SKIPPED, COMPLETED }

  public static void initialize(android.content.Context context, String gameId, boolean testMode,
      IUnityAdsInitializationListener listener) {}
  public static boolean isInitialized() { return false; }
  public static boolean isSupported() { return false; }
  public static String getVersion() { return ""; }
  public static void load(String placementId, IUnityAdsLoadListener listener) {}
  public static void show(android.app.Activity activity, String placementId,
      UnityAdsShowOptions options, IUnityAdsShowListener listener) {}
}
