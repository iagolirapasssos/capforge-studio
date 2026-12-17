// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

public final class PendingPurchasesParams {
  public static Builder newBuilder() { return new Builder(); }

  public static final class Builder {
    public Builder enableOneTimeProducts() { return this; }
    public PendingPurchasesParams build() { return new PendingPurchasesParams(); }
  }
}
