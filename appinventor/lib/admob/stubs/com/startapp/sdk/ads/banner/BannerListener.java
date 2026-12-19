package com.startapp.sdk.ads.banner;

public interface BannerListener {
  void onReceiveAd(android.view.View banner);
  void onFailedToReceiveAd(android.view.View banner);
  void onImpression(android.view.View banner);
  void onClick(android.view.View banner);
}
