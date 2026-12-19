// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.ads;

import android.app.Activity;
import android.view.View;

import com.startapp.sdk.ads.banner.Banner;
import com.startapp.sdk.ads.banner.BannerListener;
import com.startapp.sdk.ads.banner.Mrec;
import com.startapp.sdk.adsbase.Ad;
import com.startapp.sdk.adsbase.StartAppAd;
import com.startapp.sdk.adsbase.StartAppSDK;
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener;
import com.startapp.sdk.adsbase.adlisteners.AdEventListener;
import com.startapp.sdk.adsbase.adlisteners.VideoListener;

/**
 * The only class that talks to the Start.io SDK. The Start.io components call it inside
 * try/catch, so an app without the SDK reports an error event instead of closing.
 */
public final class StartIoSdk {
  private static String initializedFor;

  private StartIoSdk() {
  }

  public static void init(Activity activity, String appId, boolean testMode) {
    StartAppSDK.setTestAdsEnabled(testMode);
    if (!appId.equals(initializedFor)) {
      initializedFor = appId;
      StartAppSDK.init(activity.getApplicationContext(), appId, false);
      // No splash ad and no ad when the user comes back: the app decides when ads show.
      StartAppAd.disableSplash();
      StartAppAd.disableAutoInterstitial();
    }
  }

  private static BannerListener bannerListener(final AdEvents events) {
    return new BannerListener() {
      @Override
      public void onReceiveAd(View banner) {
        events.onLoaded();
      }

      @Override
      public void onFailedToReceiveAd(View banner) {
        events.onFailedToLoad(3, "Start.io had no ad to show.");
      }

      @Override
      public void onImpression(View banner) {
        events.onShown();
      }

      @Override
      public void onClick(View banner) {
        events.onClicked();
      }
    };
  }

  /** A banner (320x50) or, for "MediumRectangle", a 300x250 ad. */
  public static View newBanner(Activity activity, String size, AdEvents events) {
    if ("MediumRectangle".equals(size)) {
      return new Mrec(activity, bannerListener(events));
    }
    return new Banner(activity, bannerListener(events));
  }

  public static void loadBanner(View banner) {
    if (banner instanceof Mrec) {
      ((Mrec) banner).loadAd(300, 250);
    } else if (banner instanceof Banner) {
      ((Banner) banner).loadAd(320, 50);
    }
  }

  /** A full-screen ad: Interstitial, Video or Rewarded. */
  public static Object newFullScreen(Activity activity) {
    return new StartAppAd(activity);
  }

  public static void load(Object ad, String kind, final AdEvents events) {
    StartAppAd.AdMode mode = "Rewarded".equals(kind) ? StartAppAd.AdMode.REWARDED_VIDEO
        : "Video".equals(kind) ? StartAppAd.AdMode.VIDEO : StartAppAd.AdMode.AUTOMATIC;
    StartAppAd a = (StartAppAd) ad;
    if (mode == StartAppAd.AdMode.REWARDED_VIDEO) {
      a.setVideoListener(new VideoListener() {
        @Override
        public void onVideoCompleted() {
          events.onReward("reward", 1);
        }
      });
    }
    a.loadAd(mode, new AdEventListener() {
      @Override
      public void onReceiveAd(Ad loaded) {
        events.onLoaded();
      }

      @Override
      public void onFailedToReceiveAd(Ad failed) {
        String m = failed == null ? null : failed.getErrorMessage();
        events.onFailedToLoad(3, m == null || m.isEmpty() ? "Start.io had no ad to show." : m);
      }
    });
  }

  public static boolean isReady(Object ad) {
    return ad != null && ((StartAppAd) ad).isReady();
  }

  public static void show(Object ad, final AdEvents events) {
    boolean shown = ((StartAppAd) ad).showAd(new AdDisplayListener() {
      @Override
      public void adHidden(Ad a) {
        events.onDismissed();
      }

      @Override
      public void adDisplayed(Ad a) {
        events.onShown();
      }

      @Override
      public void adClicked(Ad a) {
        events.onClicked();
      }

      @Override
      public void adNotDisplayed(Ad a) {
        String m = a == null ? null : a.getErrorMessage();
        events.onFailedToShow(m == null || m.isEmpty() ? "The ad could not be shown." : m);
      }
    });
    if (!shown) {
      events.onFailedToShow("The ad is not ready. Call LoadAd and wait for AdLoaded.");
    }
  }
}
