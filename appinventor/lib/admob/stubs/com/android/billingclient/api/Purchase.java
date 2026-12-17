// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

import java.util.List;

public class Purchase {
  public @interface PurchaseState {
    int UNSPECIFIED_STATE = 0;
    int PURCHASED = 1;
    int PENDING = 2;
  }

  public String getOrderId() { return null; }
  public String getPackageName() { return null; }
  public List<String> getProducts() { return null; }
  public String getPurchaseToken() { return null; }
  public long getPurchaseTime() { return 0; }
  public int getPurchaseState() { return 0; }
  public boolean isAcknowledged() { return false; }
  public boolean isAutoRenewing() { return false; }
  public int getQuantity() { return 1; }
  public String getOriginalJson() { return null; }
  public String getSignature() { return null; }
}
