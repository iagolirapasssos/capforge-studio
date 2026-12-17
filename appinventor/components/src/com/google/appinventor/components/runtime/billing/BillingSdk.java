// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.billing;

import android.app.Activity;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.AcknowledgePurchaseResponseListener;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.ConsumeResponseListener;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.ProductDetailsResponseListener;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesResponseListener;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryProductDetailsResult;
import com.android.billingclient.api.QueryPurchasesParams;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The only class that talks to the Google Play Billing Library. The
 * InAppBilling component creates and calls it inside try/catch, so an app
 * built without the library reports an error event instead of closing.
 */
public final class BillingSdk {
  public static final String INAPP = BillingClient.ProductType.INAPP;
  public static final String SUBS = BillingClient.ProductType.SUBS;

  private final Activity activity;
  private final BillingEvents events;
  private final BillingClient client;
  private final Map<String, ProductDetails> products =
      Collections.synchronizedMap(new HashMap<String, ProductDetails>());
  private volatile boolean autoAcknowledge = true;

  public BillingSdk(Activity activity, BillingEvents events) {
    this.activity = activity;
    this.events = events;
    client = BillingClient.newBuilder(activity.getApplicationContext())
        .setListener(new PurchasesUpdatedListener() {
          @Override
          public void onPurchasesUpdated(BillingResult result, List<Purchase> purchases) {
            purchasesUpdated(result, purchases);
          }
        })
        .enablePendingPurchases(PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build();
  }

  public void setAutoAcknowledge(boolean auto) {
    autoAcknowledge = auto;
  }

  public boolean isReady() {
    return client.isReady();
  }

  public void connect() {
    if (client.isReady()) {
      events.onConnected();
      return;
    }
    client.startConnection(new BillingClientStateListener() {
      @Override
      public void onBillingSetupFinished(BillingResult result) {
        if (result.getResponseCode() == BillingClient.BillingResponseCode.OK) {
          events.onConnected();
        } else {
          error("Connect", result);
        }
      }

      @Override
      public void onBillingServiceDisconnected() {
        events.onDisconnected();
      }
    });
  }

  public void disconnect() {
    client.endConnection();
  }

  // ---------- Products ----------

  /** Asks Google Play for the products and reports them with onProducts. */
  public void queryProducts(final List<String> ids, final String type) {
    queryDetails(ids, type, new Runnable() {
      @Override
      public void run() {
        List<Map<Object, Object>> out = new ArrayList<>();
        for (String id : ids) {
          ProductDetails d = products.get(type + ":" + id);
          if (d != null) {
            out.add(productMap(d));
          }
        }
        events.onProducts(out);
      }
    }, SUBS.equals(type) ? "QuerySubscriptions" : "QueryProducts");
  }

  private void queryDetails(List<String> ids, final String type, final Runnable then,
      final String action) {
    if (ids.isEmpty()) {
      then.run();
      return;
    }
    List<QueryProductDetailsParams.Product> list = new ArrayList<>();
    for (String id : ids) {
      list.add(QueryProductDetailsParams.Product.newBuilder()
          .setProductId(id).setProductType(type).build());
    }
    client.queryProductDetailsAsync(
        QueryProductDetailsParams.newBuilder().setProductList(list).build(),
        new ProductDetailsResponseListener() {
          private final AtomicBoolean done = new AtomicBoolean();

          @Override
          public void onProductDetailsResponse(BillingResult result,
              QueryProductDetailsResult details) {
            // Play Billing can answer twice, a timeout and then a disconnect.
            if (done.getAndSet(true)) {
              return;
            }
            if (result.getResponseCode() != BillingClient.BillingResponseCode.OK) {
              error(action, result);
              return;
            }
            List<ProductDetails> found = details == null ? null : details.getProductDetailsList();
            if (found != null) {
              for (ProductDetails d : found) {
                products.put(type + ":" + d.getProductId(), d);
              }
            }
            then.run();
          }
        });
  }

  private static Map<Object, Object> productMap(ProductDetails d) {
    Map<Object, Object> m = new LinkedHashMap<>();
    m.put("ProductId", d.getProductId());
    m.put("Type", d.getProductType());
    m.put("Title", nz(d.getTitle()));
    m.put("Name", nz(d.getName()));
    m.put("Description", nz(d.getDescription()));
    ProductDetails.OneTimePurchaseOfferDetails one = d.getOneTimePurchaseOfferDetails();
    List<Object> offers = new ArrayList<>();
    if (one != null) {
      m.put("Price", nz(one.getFormattedPrice()));
      m.put("PriceMicros", one.getPriceAmountMicros());
      m.put("Currency", nz(one.getPriceCurrencyCode()));
    }
    List<ProductDetails.SubscriptionOfferDetails> subs = d.getSubscriptionOfferDetails();
    if (subs != null) {
      for (ProductDetails.SubscriptionOfferDetails o : subs) {
        Map<Object, Object> om = new LinkedHashMap<>();
        om.put("BasePlanId", nz(o.getBasePlanId()));
        om.put("OfferId", nz(o.getOfferId()));
        List<Object> phases = new ArrayList<>();
        ProductDetails.PricingPhases pp = o.getPricingPhases();
        if (pp != null && pp.getPricingPhaseList() != null) {
          for (ProductDetails.PricingPhase p : pp.getPricingPhaseList()) {
            Map<Object, Object> pm = new LinkedHashMap<>();
            pm.put("Price", nz(p.getFormattedPrice()));
            pm.put("PriceMicros", p.getPriceAmountMicros());
            pm.put("Currency", nz(p.getPriceCurrencyCode()));
            pm.put("BillingPeriod", nz(p.getBillingPeriod()));
            pm.put("BillingCycles", p.getBillingCycleCount());
            phases.add(pm);
          }
        }
        om.put("Phases", phases);
        if (!phases.isEmpty()) {
          // The price the user pays after any free trial or intro price.
          @SuppressWarnings("unchecked")
          Map<Object, Object> last = (Map<Object, Object>) phases.get(phases.size() - 1);
          om.put("Price", last.get("Price"));
          om.put("BillingPeriod", last.get("BillingPeriod"));
          if (!m.containsKey("Price")) {
            m.put("Price", last.get("Price"));
            m.put("PriceMicros", last.get("PriceMicros"));
            m.put("Currency", last.get("Currency"));
          }
        }
        offers.add(om);
      }
    }
    m.put("Offers", offers);
    return m;
  }

  // ---------- Buying ----------

  /** Opens Google Play's purchase screen for a one-time product. */
  public void buy(final String productId) {
    final String key = INAPP + ":" + productId;
    if (products.containsKey(key)) {
      launch(products.get(key), null, "Buy");
      return;
    }
    queryDetails(Collections.singletonList(productId), INAPP, new Runnable() {
      @Override
      public void run() {
        ProductDetails d = products.get(key);
        if (d == null) {
          events.onError("Buy", BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
              "Google Play has no product " + productId + " for this app");
        } else {
          launch(d, null, "Buy");
        }
      }
    }, "Buy");
  }

  /**
   * Opens Google Play's purchase screen for a subscription. basePlanId picks
   * the base plan; when it is empty, the first plan Google Play lists is used.
   */
  public void subscribe(final String productId, final String basePlanId) {
    final String key = SUBS + ":" + productId;
    if (products.containsKey(key)) {
      launchSubscription(products.get(key), productId, basePlanId);
      return;
    }
    queryDetails(Collections.singletonList(productId), SUBS, new Runnable() {
      @Override
      public void run() {
        launchSubscription(products.get(key), productId, basePlanId);
      }
    }, "Subscribe");
  }

  private void launchSubscription(ProductDetails d, String productId, String basePlanId) {
    if (d == null) {
      events.onError("Subscribe", BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
          "Google Play has no subscription " + productId + " for this app");
      return;
    }
    List<ProductDetails.SubscriptionOfferDetails> offers = d.getSubscriptionOfferDetails();
    String token = null;
    if (offers != null) {
      // An offer (free trial, intro price) of the plan comes before the plain
      // base plan, as Google Play lists only the offers the user can still get.
      for (ProductDetails.SubscriptionOfferDetails o : offers) {
        if (basePlanId.isEmpty() || basePlanId.equals(o.getBasePlanId())) {
          if (token == null || o.getOfferId() != null) {
            token = o.getOfferToken();
          }
          if (o.getOfferId() != null) {
            break;
          }
        }
      }
    }
    if (token == null) {
      events.onError("Subscribe", BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
          "The subscription " + productId + " has no base plan " + basePlanId);
      return;
    }
    launch(d, token, "Subscribe");
  }

  private void launch(final ProductDetails d, final String offerToken, final String action) {
    activity.runOnUiThread(new Runnable() {
      @Override
      public void run() {
        BillingFlowParams.ProductDetailsParams.Builder p =
            BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d);
        if (offerToken != null) {
          p.setOfferToken(offerToken);
        }
        List<BillingFlowParams.ProductDetailsParams> list = new ArrayList<>();
        list.add(p.build());
        BillingResult r = client.launchBillingFlow(activity,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(list).build());
        if (r.getResponseCode() != BillingClient.BillingResponseCode.OK) {
          error(action, r);
        }
      }
    });
  }

  private void purchasesUpdated(BillingResult result, List<Purchase> purchases) {
    int code = result.getResponseCode();
    if (code == BillingClient.BillingResponseCode.OK && purchases != null) {
      for (Purchase p : purchases) {
        handle(p);
        events.onPurchaseUpdated(purchaseMap(p));
      }
    } else if (code == BillingClient.BillingResponseCode.USER_CANCELED) {
      events.onCanceled();
    } else {
      error("Purchase", result);
    }
  }

  /** Acknowledges a paid purchase, as Google Play refunds one left unacknowledged for 3 days. */
  private void handle(Purchase p) {
    if (autoAcknowledge && p.getPurchaseState() == Purchase.PurchaseState.PURCHASED
        && !p.isAcknowledged()) {
      acknowledge(p.getPurchaseToken());
    }
  }

  // ---------- Purchases the user owns ----------

  /** Reports the user's active purchases of both kinds with onPurchases. */
  public void queryPurchases() {
    final List<Map<Object, Object>> all = new ArrayList<>();
    client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(INAPP).build(),
        new PurchasesResponseListener() {
          private final AtomicBoolean done = new AtomicBoolean();

          @Override
          public void onQueryPurchasesResponse(BillingResult result, List<Purchase> inapp) {
            if (done.getAndSet(true)) {
              return;
            }
            if (result.getResponseCode() != BillingClient.BillingResponseCode.OK) {
              error("RestorePurchases", result);
              return;
            }
            addAll(all, inapp);
            client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(SUBS).build(),
                new PurchasesResponseListener() {
                  private final AtomicBoolean done2 = new AtomicBoolean();

                  @Override
                  public void onQueryPurchasesResponse(BillingResult r2, List<Purchase> subs) {
                    if (done2.getAndSet(true)) {
                      return;
                    }
                    // A device whose Google Play cannot sell subscriptions still
                    // reports its one-time products.
                    if (r2.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                      addAll(all, subs);
                    }
                    events.onPurchases(all);
                  }
                });
          }
        });
  }

  private void addAll(List<Map<Object, Object>> out, List<Purchase> purchases) {
    if (purchases == null) {
      return;
    }
    for (Purchase p : purchases) {
      handle(p);
      out.add(purchaseMap(p));
    }
  }

  private static Map<Object, Object> purchaseMap(Purchase p) {
    Map<Object, Object> m = new LinkedHashMap<>();
    List<String> ids = p.getProducts();
    m.put("ProductId", ids == null || ids.isEmpty() ? "" : ids.get(0));
    m.put("Products", ids == null ? new ArrayList<String>() : new ArrayList<>(ids));
    m.put("OrderId", nz(p.getOrderId()));
    m.put("PurchaseToken", nz(p.getPurchaseToken()));
    m.put("PurchaseTime", p.getPurchaseTime());
    int state = p.getPurchaseState();
    m.put("State", state == Purchase.PurchaseState.PURCHASED ? "purchased"
        : state == Purchase.PurchaseState.PENDING ? "pending" : "unknown");
    m.put("Acknowledged", p.isAcknowledged());
    m.put("AutoRenewing", p.isAutoRenewing());
    m.put("Quantity", p.getQuantity());
    m.put("OriginalJson", nz(p.getOriginalJson()));
    m.put("Signature", nz(p.getSignature()));
    return m;
  }

  public void consume(final String token) {
    client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build(),
        new ConsumeResponseListener() {
          private final AtomicBoolean done = new AtomicBoolean();

          @Override
          public void onConsumeResponse(BillingResult result, String purchaseToken) {
            if (done.getAndSet(true)) {
              return;
            }
            if (result.getResponseCode() == BillingClient.BillingResponseCode.OK) {
              events.onConsumed(token);
            } else {
              error("Consume", result);
            }
          }
        });
  }

  public void acknowledge(final String token) {
    client.acknowledgePurchase(
        AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build(),
        new AcknowledgePurchaseResponseListener() {
          private final AtomicBoolean done = new AtomicBoolean();

          @Override
          public void onAcknowledgePurchaseResponse(BillingResult result) {
            if (done.getAndSet(true)) {
              return;
            }
            if (result.getResponseCode() == BillingClient.BillingResponseCode.OK) {
              events.onAcknowledged(token);
            } else {
              error("Acknowledge", result);
            }
          }
        });
  }

  // ---------- Errors ----------

  private void error(String action, BillingResult result) {
    int code = result.getResponseCode();
    String msg = result.getDebugMessage();
    events.onError(action, code, codeName(code) + (msg == null || msg.isEmpty() ? "" : ": " + msg));
  }

  /** The name of a Play Billing response code, like ITEM_ALREADY_OWNED. */
  public static String codeName(int code) {
    switch (code) {
      case BillingClient.BillingResponseCode.SERVICE_TIMEOUT: return "SERVICE_TIMEOUT";
      case BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED: return "FEATURE_NOT_SUPPORTED";
      case BillingClient.BillingResponseCode.SERVICE_DISCONNECTED: return "SERVICE_DISCONNECTED";
      case BillingClient.BillingResponseCode.OK: return "OK";
      case BillingClient.BillingResponseCode.USER_CANCELED: return "USER_CANCELED";
      case BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE: return "SERVICE_UNAVAILABLE";
      case BillingClient.BillingResponseCode.BILLING_UNAVAILABLE: return "BILLING_UNAVAILABLE";
      case BillingClient.BillingResponseCode.ITEM_UNAVAILABLE: return "ITEM_UNAVAILABLE";
      case BillingClient.BillingResponseCode.DEVELOPER_ERROR: return "DEVELOPER_ERROR";
      case BillingClient.BillingResponseCode.ERROR: return "ERROR";
      case BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED: return "ITEM_ALREADY_OWNED";
      case BillingClient.BillingResponseCode.ITEM_NOT_OWNED: return "ITEM_NOT_OWNED";
      case BillingClient.BillingResponseCode.NETWORK_ERROR: return "NETWORK_ERROR";
      default: return "CODE_" + code;
    }
  }

  private static String nz(String s) {
    return s == null ? "" : s;
  }
}
