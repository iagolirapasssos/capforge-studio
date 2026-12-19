package com.startapp.sdk.adsbase.adlisteners;

public interface AdDisplayListener {
  void adHidden(com.startapp.sdk.adsbase.Ad ad);
  void adDisplayed(com.startapp.sdk.adsbase.Ad ad);
  void adClicked(com.startapp.sdk.adsbase.Ad ad);
  void adNotDisplayed(com.startapp.sdk.adsbase.Ad ad);
}
