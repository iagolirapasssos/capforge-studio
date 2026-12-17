// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

public interface AcknowledgePurchaseResponseListener {
  void onAcknowledgePurchaseResponse(BillingResult result);
}
