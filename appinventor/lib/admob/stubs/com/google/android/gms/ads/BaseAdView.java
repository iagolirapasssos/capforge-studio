package com.google.android.gms.ads;
public abstract class BaseAdView extends android.view.ViewGroup {
  BaseAdView(android.content.Context c) { super(c); }
  public void loadAd(AdRequest r) { }
  public void setAdListener(AdListener l) { }
  public void setAdSize(AdSize s) { }
  public void setAdUnitId(String id) { }
  public void pause() { }
  public void resume() { }
  public void destroy() { }
}
