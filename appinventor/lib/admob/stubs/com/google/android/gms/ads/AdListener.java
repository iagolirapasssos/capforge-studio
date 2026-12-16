package com.google.android.gms.ads;
public abstract class AdListener {
  public void onAdClicked() { }
  public void onAdClosed() { }
  public void onAdFailedToLoad(LoadAdError e) { }
  public void onAdImpression() { }
  public void onAdLoaded() { }
  public void onAdOpened() { }
}
