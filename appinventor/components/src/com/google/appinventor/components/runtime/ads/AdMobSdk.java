// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.ads;

import android.app.Activity;
import android.util.DisplayMetrics;
import android.view.View;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.OnUserEarnedRewardListener;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardItem;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

/**
 * The only class that talks to the Google Mobile Ads SDK. The AdMob components
 * call it inside try/catch, so an app without the SDK reports an error event
 * instead of closing.
 */
public final class AdMobSdk {
  /** Google's sample ad units, which always serve test ads. */
  public static final String TEST_BANNER = "ca-app-pub-3940256099942544/9214589741";
  public static final String TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712";
  public static final String TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917";

  private static boolean initialized;

  private AdMobSdk() {
  }

  public static void init(Activity activity) {
    if (!initialized) {
      initialized = true;
      MobileAds.initialize(activity.getApplicationContext());
    }
  }

  private static AdRequest request() {
    return new AdRequest.Builder().build();
  }

  // ---------- Banner ----------

  public static View newBanner(Activity activity, String unitId, String size, final AdEvents events) {
    init(activity);
    AdView view = new AdView(activity);
    view.setAdUnitId(unitId);
    view.setAdSize(adSize(activity, size));
    view.setAdListener(new AdListener() {
      @Override
      public void onAdLoaded() {
        events.onLoaded();
      }

      @Override
      public void onAdFailedToLoad(LoadAdError error) {
        events.onFailedToLoad(error.getCode(), error.getMessage());
      }

      @Override
      public void onAdOpened() {
        events.onShown();
      }

      @Override
      public void onAdClosed() {
        events.onDismissed();
      }

      @Override
      public void onAdClicked() {
        events.onClicked();
      }
    });
    return view;
  }

  public static void loadBanner(View banner) {
    ((AdView) banner).loadAd(request());
  }

  public static void pauseBanner(View banner) {
    ((AdView) banner).pause();
  }

  public static void resumeBanner(View banner) {
    ((AdView) banner).resume();
  }

  public static void destroyBanner(View banner) {
    ((AdView) banner).destroy();
  }

  private static AdSize adSize(Activity activity, String size) {
    if ("LargeBanner".equals(size)) {
      return AdSize.LARGE_BANNER;
    } else if ("MediumRectangle".equals(size)) {
      return AdSize.MEDIUM_RECTANGLE;
    } else if ("FullBanner".equals(size)) {
      return AdSize.FULL_BANNER;
    } else if ("Leaderboard".equals(size)) {
      return AdSize.LEADERBOARD;
    } else if ("Banner".equals(size)) {
      return AdSize.BANNER;
    }
    // Adaptive: as wide as the screen, with the height Google picks for it.
    DisplayMetrics m = activity.getResources().getDisplayMetrics();
    int widthDp = (int) (m.widthPixels / m.density);
    return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp);
  }

  // ---------- Full screen ads ----------

  private static FullScreenContentCallback fullScreen(final AdEvents events) {
    return new FullScreenContentCallback() {
      @Override
      public void onAdShowedFullScreenContent() {
        events.onShown();
      }

      @Override
      public void onAdDismissedFullScreenContent() {
        events.onDismissed();
      }

      @Override
      public void onAdFailedToShowFullScreenContent(AdError error) {
        events.onFailedToShow(error.getMessage());
      }

      @Override
      public void onAdClicked() {
        events.onClicked();
      }
    };
  }

  /** Holds a loaded interstitial or rewarded ad. */
  public static final class Loaded {
    private Object ad;

    public boolean isLoaded() {
      return ad != null;
    }

    public void clear() {
      ad = null;
    }
  }

  public static void loadInterstitial(Activity activity, String unitId, final Loaded slot,
      final AdEvents events) {
    init(activity);
    InterstitialAd.load(activity, unitId, request(), new InterstitialAdLoadCallback() {
      @Override
      public void onAdLoaded(InterstitialAd ad) {
        ad.setFullScreenContentCallback(fullScreen(events));
        slot.ad = ad;
        events.onLoaded();
      }

      @Override
      public void onAdFailedToLoad(LoadAdError error) {
        slot.ad = null;
        events.onFailedToLoad(error.getCode(), error.getMessage());
      }
    });
  }

  public static void showInterstitial(Activity activity, Loaded slot) {
    InterstitialAd ad = (InterstitialAd) slot.ad;
    slot.ad = null;  // an interstitial can be shown once
    ad.show(activity);
  }

  public static void loadRewarded(Activity activity, String unitId, final Loaded slot,
      final AdEvents events) {
    init(activity);
    RewardedAd.load(activity, unitId, request(), new RewardedAdLoadCallback() {
      @Override
      public void onAdLoaded(RewardedAd ad) {
        ad.setFullScreenContentCallback(fullScreen(events));
        slot.ad = ad;
        events.onLoaded();
      }

      @Override
      public void onAdFailedToLoad(LoadAdError error) {
        slot.ad = null;
        events.onFailedToLoad(error.getCode(), error.getMessage());
      }
    });
  }

  public static void showRewarded(Activity activity, Loaded slot, final AdEvents events) {
    RewardedAd ad = (RewardedAd) slot.ad;
    slot.ad = null;
    ad.show(activity, new OnUserEarnedRewardListener() {
      @Override
      public void onUserEarnedReward(RewardItem item) {
        events.onReward(item.getType(), item.getAmount());
      }
    });
  }
}
