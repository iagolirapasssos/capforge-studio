package com.unity3d.services.banners;

public class BannerView extends android.widget.RelativeLayout {
  public interface IListener {
    void onBannerLoaded(BannerView view);
    void onBannerShown(BannerView view);
    void onBannerClick(BannerView view);
    void onBannerFailedToLoad(BannerView view, BannerErrorInfo info);
    void onBannerLeftApplication(BannerView view);
  }

  public abstract static class Listener implements IListener {
    public void onBannerLoaded(BannerView view) {}
    public void onBannerShown(BannerView view) {}
    public void onBannerClick(BannerView view) {}
    public void onBannerFailedToLoad(BannerView view, BannerErrorInfo info) {}
    public void onBannerLeftApplication(BannerView view) {}
  }

  public BannerView(android.content.Context context, String placementId, UnityBannerSize size) {
    super(context);
  }
  public void setListener(IListener listener) {}
  public void load() {}
  public void destroy() {}
}
