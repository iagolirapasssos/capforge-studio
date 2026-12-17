// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

import java.util.List;

public interface PurchasesResponseListener {
  void onQueryPurchasesResponse(BillingResult result, List<Purchase> purchases);
}
