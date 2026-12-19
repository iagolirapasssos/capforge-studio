package com.startapp.sdk.adsbase;

import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener;
import com.startapp.sdk.adsbase.adlisteners.AdEventListener;
import com.startapp.sdk.adsbase.adlisteners.VideoListener;

public class StartAppAd extends Ad {
  public enum AdMode { AUTOMATIC, FULLPAGE, OFFERWALL, REWARDED_VIDEO, VIDEO, OVERLAY }

  public StartAppAd(android.content.Context context) {}
  public void loadAd(AdMode mode, AdEventListener listener) {}
  public boolean showAd(AdDisplayListener listener) { return false; }
  public void setVideoListener(VideoListener listener) {}
  public boolean isReady() { return false; }
  public String getAdId() { return null; }
  public static void disableSplash() {}
  public static void disableAutoInterstitial() {}
}
