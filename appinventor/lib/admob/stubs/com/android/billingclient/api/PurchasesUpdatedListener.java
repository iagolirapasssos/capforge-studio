// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

import java.util.List;

public interface PurchasesUpdatedListener {
  void onPurchasesUpdated(BillingResult result, List<Purchase> purchases);
}
