package com.startapp.sdk.adsbase.adlisteners;

public interface AdEventListener {
  void onReceiveAd(com.startapp.sdk.adsbase.Ad ad);
  void onFailedToReceiveAd(com.startapp.sdk.adsbase.Ad ad);
}
