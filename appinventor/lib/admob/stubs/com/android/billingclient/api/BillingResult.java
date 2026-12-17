// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

public final class BillingResult {
  public int getResponseCode() { return 0; }
  public String getDebugMessage() { return ""; }
}
