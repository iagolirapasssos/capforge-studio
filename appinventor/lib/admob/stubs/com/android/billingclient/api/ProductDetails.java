// Compile-time stand-in for the Play Billing Library. See lib/admob/stubs/README.md.
package com.android.billingclient.api;

import java.util.List;

public final class ProductDetails {
  public String getProductId() { return null; }
  public String getProductType() { return null; }
  public String getTitle() { return null; }
  public String getName() { return null; }
  public String getDescription() { return null; }
  public OneTimePurchaseOfferDetails getOneTimePurchaseOfferDetails() { return null; }
  public List<SubscriptionOfferDetails> getSubscriptionOfferDetails() { return null; }

  public static final class OneTimePurchaseOfferDetails {
    public String getFormattedPrice() { return null; }
    public long getPriceAmountMicros() { return 0; }
    public String getPriceCurrencyCode() { return null; }
  }

  public static final class SubscriptionOfferDetails {
    public String getBasePlanId() { return null; }
    public String getOfferId() { return null; }
    public String getOfferToken() { return null; }
    public PricingPhases getPricingPhases() { return null; }
  }

  public static final class PricingPhases {
    public List<PricingPhase> getPricingPhaseList() { return null; }
  }

  public static final class PricingPhase {
    public String getFormattedPrice() { return null; }
    public long getPriceAmountMicros() { return 0; }
    public String getPriceCurrencyCode() { return null; }
    public String getBillingPeriod() { return null; }
    public int getBillingCycleCount() { return 0; }
  }
}
