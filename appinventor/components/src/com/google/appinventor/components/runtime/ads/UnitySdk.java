// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.ads;

import android.app.Activity;
import android.view.View;

import com.unity3d.ads.IUnityAdsInitializationListener;
import com.unity3d.ads.IUnityAdsLoadListener;
import com.unity3d.ads.IUnityAdsShowListener;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsShowOptions;
import com.unity3d.services.banners.BannerErrorInfo;
import com.unity3d.services.banners.BannerView;
import com.unity3d.services.banners.UnityBannerSize;

/**
 * The only class that talks to the Unity Ads SDK. The Unity ad components call it inside
 * try/catch, so an app without the SDK reports an error event instead of closing.
 */
public final class UnitySdk {
  /** Runs once Unity Ads is ready, or with the reason it is not. */
  public interface Ready {
    void ready(String error);
  }

  private static String initializedFor;
  private static boolean done;
  private static String failure;
  private static final java.util.List<Ready> waiting = new java.util.ArrayList<Ready>();

  private UnitySdk() {
  }

  public static void init(Activity activity, String gameId, boolean testMode, Ready then) {
    if (gameId.equals(initializedFor)) {
      if (done) {
        then.ready(failure);
      } else {
        waiting.add(then);
      }
      return;
    }
    initializedFor = gameId;
    done = false;
    failure = null;
    waiting.add(then);
    UnityAds.initialize(activity.getApplicationContext(), gameId, testMode,
        new IUnityAdsInitializationListener() {
          @Override
          public void onInitializationComplete() {
            finish(null);
          }

          @Override
          public void onInitializationFailed(UnityAds.UnityAdsInitializationError error,
              String message) {
            finish("Unity Ads could not start: " + message);
          }
        });
  }

  private static void finish(String error) {
    done = true;
    failure = error;
    java.util.List<Ready> list = new java.util.ArrayList<Ready>(waiting);
    waiting.clear();
    for (Ready r : list) {
      r.ready(error);
    }
  }

  public static View newBanner(Activity activity, String placementId, String size,
      final AdEvents events) {
    UnityBannerSize s = "Leaderboard".equals(size) ? new UnityBannerSize(728, 90)
        : "MediumRectangle".equals(size) ? new UnityBannerSize(300, 250)
        : new UnityBannerSize(320, 50);
    BannerView view = new BannerView(activity, placementId, s);
    view.setListener(new BannerView.IListener() {
      @Override
      public void onBannerLoaded(BannerView v) {
        events.onLoaded();
      }

      @Override
      public void onBannerShown(BannerView v) {
        events.onShown();
      }

      @Override
      public void onBannerClick(BannerView v) {
        events.onClicked();
      }

      @Override
      public void onBannerFailedToLoad(BannerView v, BannerErrorInfo info) {
        events.onFailedToLoad(info == null ? 0 : info.publicErrorCode,
            info == null || info.errorMessage == null ? "No ad" : info.errorMessage);
      }

      @Override
      public void onBannerLeftApplication(BannerView v) {
      }
    });
    return view;
  }

  public static void loadBanner(View banner) {
    ((BannerView) banner).load();
  }

  public static void destroyBanner(View banner) {
    ((BannerView) banner).destroy();
  }

  public static void load(String placementId, final AdEvents events) {
    UnityAds.load(placementId, new IUnityAdsLoadListener() {
      @Override
      public void onUnityAdsAdLoaded(String id) {
        events.onLoaded();
      }

      @Override
      public void onUnityAdsFailedToLoad(String id, UnityAds.UnityAdsLoadError error,
          String message) {
        events.onFailedToLoad(error == UnityAds.UnityAdsLoadError.NO_FILL ? 3 : 0,
            error + ": " + message);
      }
    });
  }

  public static void show(Activity activity, String placementId, final boolean rewarded,
      final AdEvents events) {
    UnityAds.show(activity, placementId, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
      @Override
      public void onUnityAdsShowFailure(String id, UnityAds.UnityAdsShowError error,
          String message) {
        events.onFailedToShow(error + ": " + message);
      }

      @Override
      public void onUnityAdsShowStart(String id) {
        events.onShown();
      }

      @Override
      public void onUnityAdsShowClick(String id) {
        events.onClicked();
      }

      @Override
      public void onUnityAdsShowComplete(String id, UnityAds.UnityAdsShowCompletionState state) {
        if (rewarded && state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
          events.onReward("reward", 1);
        }
        events.onDismissed();
      }
    });
  }
}
