// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

import android.app.Activity;
import android.content.Context;

public abstract class BillingClient {
  public @interface BillingResponseCode {
    int SERVICE_TIMEOUT = -3;
    int FEATURE_NOT_SUPPORTED = -2;
    int SERVICE_DISCONNECTED = -1;
    int OK = 0;
    int USER_CANCELED = 1;
    int SERVICE_UNAVAILABLE = 2;
    int BILLING_UNAVAILABLE = 3;
    int ITEM_UNAVAILABLE = 4;
    int DEVELOPER_ERROR = 5;
    int ERROR = 6;
    int ITEM_ALREADY_OWNED = 7;
    int ITEM_NOT_OWNED = 8;
    int NETWORK_ERROR = 12;
  }

  public @interface ProductType {
    String INAPP = "inapp";
    String SUBS = "subs";
  }

  public static Builder newBuilder(Context context) {
    throw new UnsupportedOperationException();
  }

  public abstract boolean isReady();
  public abstract void startConnection(BillingClientStateListener listener);
  public abstract void endConnection();
  public abstract BillingResult launchBillingFlow(Activity activity, BillingFlowParams params);
  public abstract void queryProductDetailsAsync(QueryProductDetailsParams params,
      ProductDetailsResponseListener listener);
  public abstract void queryPurchasesAsync(QueryPurchasesParams params,
      PurchasesResponseListener listener);
  public abstract void consumeAsync(ConsumeParams params, ConsumeResponseListener listener);
  public abstract void acknowledgePurchase(AcknowledgePurchaseParams params,
      AcknowledgePurchaseResponseListener listener);

  public static final class Builder {
    public Builder setListener(PurchasesUpdatedListener listener) { return this; }
    public Builder enablePendingPurchases(PendingPurchasesParams params) { return this; }
    public Builder enableAutoServiceReconnection() { return this; }
    public BillingClient build() { throw new UnsupportedOperationException(); }
  }
}
