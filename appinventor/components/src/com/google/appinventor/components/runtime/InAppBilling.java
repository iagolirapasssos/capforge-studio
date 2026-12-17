// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesActivities;
import com.google.appinventor.components.annotations.UsesApplicationMetadata;
import com.google.appinventor.components.annotations.UsesBroadcastReceivers;
import com.google.appinventor.components.annotations.UsesLibraries;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.annotations.UsesQueries;
import com.google.appinventor.components.annotations.UsesServices;
import com.google.appinventor.components.annotations.androidmanifest.ActionElement;
import com.google.appinventor.components.annotations.androidmanifest.ActivityElement;
import com.google.appinventor.components.annotations.androidmanifest.IntentFilterElement;
import com.google.appinventor.components.annotations.androidmanifest.MetaDataElement;
import com.google.appinventor.components.annotations.androidmanifest.ReceiverElement;
import com.google.appinventor.components.annotations.androidmanifest.ServiceElement;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.billing.BillingEvents;
import com.google.appinventor.components.runtime.billing.BillingLibraries;
import com.google.appinventor.components.runtime.billing.BillingSdk;
import com.google.appinventor.components.runtime.util.YailDictionary;
import com.google.appinventor.components.runtime.util.YailList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sells products and subscriptions with Google Play Billing.
 */
@DesignerComponent(version = YaVersion.INAPPBILLING_COMPONENT_VERSION,
    description = "<p>Sells one-time products (coins, a full version) and subscriptions with "
        + "Google Play Billing. Create the products in the Google Play Console first, then call "
        + "<code>Connect</code> and, after <code>Connected</code>, <code>Buy</code> or "
        + "<code>Subscribe</code> with the product ID. Call <code>RestorePurchases</code> when "
        + "the app starts to learn what the user already owns.</p>"
        + "<p>Purchases work in the built app once it is uploaded to a test track of Google Play "
        + "and installed from there. Android only.</p>",
    category = ComponentCategory.PAYMENTS,
    nonVisible = true,
    androidMinSdk = 23,
    iconName = "images/inAppBilling.svg")
@SimpleObject
@UsesLibraries(libraries = BillingLibraries.LIST)
@UsesPermissions({
    "com.android.vending.BILLING",
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE"})
@UsesApplicationMetadata(metaDataElements = {
    @MetaDataElement(name = "com.google.android.play.billingclient.version",
        value = "%billingVersion%"),
    @MetaDataElement(name = "com.google.android.gms.version",
        value = "@integer/google_play_services_version")})
@UsesQueries(intents = {
    @IntentFilterElement(actionElements = {
        @ActionElement(name = "com.android.vending.billing.InAppBillingService.BIND")}),
    @IntentFilterElement(actionElements = {
        @ActionElement(name = "com.google.android.apps.play.billingtestcompanion.BillingOverrideService.BIND")})})
@UsesActivities(activities = {
    @ActivityElement(name = "com.android.billingclient.api.ProxyBillingActivity",
        configChanges = "keyboard|keyboardHidden|screenLayout|screenSize|orientation",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar"),
    @ActivityElement(name = "com.android.billingclient.api.ProxyBillingActivityV2",
        configChanges = "keyboard|keyboardHidden|screenLayout|screenSize|orientation",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar"),
    @ActivityElement(name = "com.google.android.gms.common.api.GoogleApiActivity",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar")})
@UsesServices(services = {
    @ServiceElement(name = "com.google.android.datatransport.runtime.backends.TransportBackendDiscovery",
        exported = "false",
        metaDataElements = {
            @MetaDataElement(name = "backend:com.google.android.datatransport.cct.CctBackendFactory",
                value = "cct")}),
    @ServiceElement(name = "com.google.android.datatransport.runtime.scheduling.jobscheduling.JobInfoSchedulerService",
        exported = "false", permission = "android.permission.BIND_JOB_SERVICE")})
@UsesBroadcastReceivers(receivers = {
    @ReceiverElement(name = "com.google.android.datatransport.runtime.scheduling.jobscheduling.AlarmManagerSchedulerBroadcastReceiver",
        exported = "false")})
public final class InAppBilling extends AndroidNonvisibleComponent
    implements OnDestroyListener {
  private static final String LOG_TAG = "InAppBilling";

  private final Activity activity;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final BillingSdk sdk;
  private final String missing;
  private boolean autoAcknowledge = true;

  public InAppBilling(ComponentContainer container) {
    super(container.$form());
    activity = container.$context();
    form.registerForOnDestroy(this);
    BillingSdk s = null;
    String why = null;
    try {
      s = new BillingSdk(activity, events);
    } catch (Throwable e) {
      // The library is missing (the Companion) or failed to start.
      why = String.valueOf(e);
      Log.w(LOG_TAG, "Play Billing is not available", e);
    }
    sdk = s;
    missing = why;
  }

  // ---------- Properties ----------

  /**
   * When true, a purchase is acknowledged as soon as it is paid. Google Play refunds a purchase
   * that the app does not acknowledge within 3 days. Turn it off only if your server
   * acknowledges purchases.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void AutoAcknowledge(boolean auto) {
    autoAcknowledge = auto;
    if (sdk != null) {
      sdk.setAutoAcknowledge(auto);
    }
  }

  @SimpleProperty(description = "When true, a purchase is acknowledged as soon as it is paid. "
      + "Google Play refunds a purchase that is not acknowledged within 3 days.")
  public boolean AutoAcknowledge() {
    return autoAcknowledge;
  }

  @SimpleProperty(description = "True when the app is connected to Google Play Billing.")
  public boolean IsConnected() {
    try {
      return sdk != null && sdk.isReady();
    } catch (Throwable e) {
      return false;
    }
  }

  // ---------- Methods ----------

  @SimpleFunction(description = "Connects to Google Play Billing. Call it once, for example "
      + "when the screen opens, and wait for Connected before the other blocks.")
  public void Connect() {
    if (ready("Connect")) {
      try {
        sdk.connect();
      } catch (Throwable e) {
        failed("Connect", e);
      }
    }
  }

  @SimpleFunction(description = "Closes the connection to Google Play Billing.")
  public void Disconnect() {
    try {
      if (sdk != null) {
        sdk.disconnect();
      }
    } catch (Throwable e) {
      Log.w(LOG_TAG, "Disconnect", e);
    }
  }

  @SimpleFunction(description = "Asks Google Play for the name, description and price of the "
      + "one-time products with these IDs. The answer comes in ProductsReceived.")
  public void QueryProducts(YailList productIds) {
    query("QueryProducts", productIds, BillingSdk.INAPP);
  }

  @SimpleFunction(description = "Asks Google Play for the name, plans and prices of the "
      + "subscriptions with these IDs. The answer comes in ProductsReceived.")
  public void QuerySubscriptions(YailList productIds) {
    query("QuerySubscriptions", productIds, BillingSdk.SUBS);
  }

  private void query(String action, YailList productIds, String type) {
    if (!ready(action)) {
      return;
    }
    List<String> ids = new ArrayList<>();
    for (Object o : productIds.toArray()) {
      String id = String.valueOf(o).trim();
      if (!id.isEmpty()) {
        ids.add(id);
      }
    }
    try {
      sdk.queryProducts(ids, type);
    } catch (Throwable e) {
      failed(action, e);
    }
  }

  @SimpleFunction(description = "Opens Google Play's purchase screen for a one-time product. "
      + "The result comes in PurchaseCompleted, PurchasePending, PurchaseCanceled or "
      + "BillingError.")
  public void Buy(String productId) {
    if (ready("Buy")) {
      try {
        sdk.buy(productId.trim());
      } catch (Throwable e) {
        failed("Buy", e);
      }
    }
  }

  @SimpleFunction(description = "Opens Google Play's purchase screen for a subscription. "
      + "basePlanId picks the plan, like monthly or yearly; leave it empty to use the first "
      + "plan. A free trial or intro offer of that plan is used when the user can get it.")
  public void Subscribe(String productId, String basePlanId) {
    if (ready("Subscribe")) {
      try {
        sdk.subscribe(productId.trim(), basePlanId == null ? "" : basePlanId.trim());
      } catch (Throwable e) {
        failed("Subscribe", e);
      }
    }
  }

  @SimpleFunction(description = "Asks Google Play for everything the user owns: one-time "
      + "products not consumed yet and active subscriptions. The answer comes in "
      + "PurchasesReceived. Call it when the app starts, after Connected.")
  public void RestorePurchases() {
    if (ready("RestorePurchases")) {
      try {
        sdk.queryPurchases();
      } catch (Throwable e) {
        failed("RestorePurchases", e);
      }
    }
  }

  @SimpleFunction(description = "Uses up a purchase so the user can buy the product again, "
      + "like coins or lives. Give the PurchaseToken of the purchase, after you gave the user "
      + "what they bought. Do not consume a full version or a subscription.")
  public void Consume(String purchaseToken) {
    if (ready("Consume")) {
      try {
        sdk.consume(purchaseToken);
      } catch (Throwable e) {
        failed("Consume", e);
      }
    }
  }

  @SimpleFunction(description = "Acknowledges a purchase. Only needed when AutoAcknowledge is "
      + "off: Google Play refunds a purchase that is not acknowledged within 3 days.")
  public void Acknowledge(String purchaseToken) {
    if (ready("Acknowledge")) {
      try {
        sdk.acknowledge(purchaseToken);
      } catch (Throwable e) {
        failed("Acknowledge", e);
      }
    }
  }

  @SimpleFunction(description = "Opens the Google Play page where the user can cancel or "
      + "change a subscription. Leave productId empty to open the list of all subscriptions.")
  public void OpenSubscriptionManagement(String productId) {
    String url = "https://play.google.com/store/account/subscriptions";
    String id = productId == null ? "" : productId.trim();
    if (!id.isEmpty()) {
      url += "?sku=" + Uri.encode(id) + "&package=" + Uri.encode(activity.getPackageName());
    }
    try {
      activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (Throwable e) {
      failed("OpenSubscriptionManagement", e);
    }
  }

  // ---------- Events ----------

  @SimpleEvent(description = "The app is connected to Google Play Billing.")
  public void Connected() {
    EventDispatcher.dispatchEvent(this, "Connected");
  }

  @SimpleEvent(description = "The connection to Google Play Billing was lost. It comes back "
      + "by itself when the next block needs it.")
  public void Disconnected() {
    EventDispatcher.dispatchEvent(this, "Disconnected");
  }

  @SimpleEvent(description = "The products asked for with QueryProducts or QuerySubscriptions. "
      + "Each one is a dictionary with ProductId, Type, Title, Name, Description, Price, "
      + "PriceMicros, Currency and, for subscriptions, Offers (BasePlanId, OfferId, Price, "
      + "BillingPeriod, Phases). A product ID that Google Play does not know is left out.")
  public void ProductsReceived(YailList products) {
    EventDispatcher.dispatchEvent(this, "ProductsReceived", products);
  }

  @SimpleEvent(description = "The user paid. Give them what they bought, then call Consume "
      + "for products they can buy again. purchase is a dictionary with ProductId, "
      + "PurchaseToken, OrderId, PurchaseTime, State, Acknowledged, AutoRenewing, Quantity, "
      + "OriginalJson and Signature.")
  public void PurchaseCompleted(String productId, YailDictionary purchase) {
    EventDispatcher.dispatchEvent(this, "PurchaseCompleted", productId, purchase);
  }

  @SimpleEvent(description = "The user chose a payment that finishes later, like cash at a "
      + "store. Do not give them the product yet: it comes in PurchaseCompleted or "
      + "RestorePurchases once it is paid.")
  public void PurchasePending(String productId, YailDictionary purchase) {
    EventDispatcher.dispatchEvent(this, "PurchasePending", productId, purchase);
  }

  @SimpleEvent(description = "The user closed the purchase screen without buying.")
  public void PurchaseCanceled() {
    EventDispatcher.dispatchEvent(this, "PurchaseCanceled");
  }

  @SimpleEvent(description = "Everything the user owns, from RestorePurchases: a list of "
      + "purchase dictionaries. Check State: only \"purchased\" ones are paid.")
  public void PurchasesReceived(YailList purchases) {
    EventDispatcher.dispatchEvent(this, "PurchasesReceived", purchases);
  }

  @SimpleEvent(description = "A purchase was consumed and the product can be bought again.")
  public void PurchaseConsumed(String purchaseToken) {
    EventDispatcher.dispatchEvent(this, "PurchaseConsumed", purchaseToken);
  }

  @SimpleEvent(description = "A purchase was acknowledged, so Google Play will not refund it.")
  public void PurchaseAcknowledged(String purchaseToken) {
    EventDispatcher.dispatchEvent(this, "PurchaseAcknowledged", purchaseToken);
  }

  @SimpleEvent(description = "Something went wrong. action is the block that failed, code is "
      + "Google Play's response code (7 means the user already owns the product, 3 means "
      + "Google Play Billing is not available on this device) and message says more.")
  public void BillingError(String action, int code, String message) {
    EventDispatcher.dispatchEvent(this, "BillingError", action, code, message);
  }

  // ---------- Helpers ----------

  private boolean ready(String action) {
    if (sdk != null) {
      return true;
    }
    BillingError(action, 3, "Google Play Billing works in the built app (APK or AAB), "
        + "not in the Companion" + (missing == null ? "" : " (" + missing + ")"));
    return false;
  }

  private void failed(final String action, Throwable e) {
    Log.e(LOG_TAG, action, e);
    final String msg = String.valueOf(e);
    handler.post(new Runnable() {
      @Override
      public void run() {
        BillingError(action, 6, msg);
      }
    });
  }

  private void post(Runnable r) {
    handler.post(r);
  }

  @SuppressWarnings("unchecked")
  private static YailDictionary dict(Map<Object, Object> m) {
    YailDictionary d = new YailDictionary();
    for (Map.Entry<Object, Object> e : m.entrySet()) {
      d.put(e.getKey(), yail(e.getValue()));
    }
    return d;
  }

  @SuppressWarnings("unchecked")
  private static Object yail(Object v) {
    if (v instanceof Map) {
      return dict((Map<Object, Object>) v);
    }
    if (v instanceof List) {
      List<Object> out = new ArrayList<>();
      for (Object o : (List<Object>) v) {
        out.add(yail(o));
      }
      return YailList.makeList(out);
    }
    return v;
  }

  private final BillingEvents events = new BillingEvents() {
    @Override
    public void onConnected() {
      post(new Runnable() {
        @Override
        public void run() {
          Connected();
        }
      });
    }

    @Override
    public void onDisconnected() {
      post(new Runnable() {
        @Override
        public void run() {
          Disconnected();
        }
      });
    }

    @Override
    public void onError(final String action, final int code, final String message) {
      post(new Runnable() {
        @Override
        public void run() {
          BillingError(action, code, message);
        }
      });
    }

    @Override
    public void onProducts(final List<Map<Object, Object>> products) {
      post(new Runnable() {
        @Override
        public void run() {
          ProductsReceived((YailList) yail(products));
        }
      });
    }

    @Override
    public void onPurchaseUpdated(final Map<Object, Object> purchase) {
      post(new Runnable() {
        @Override
        public void run() {
          String id = String.valueOf(purchase.get("ProductId"));
          if ("pending".equals(purchase.get("State"))) {
            PurchasePending(id, dict(purchase));
          } else {
            PurchaseCompleted(id, dict(purchase));
          }
        }
      });
    }

    @Override
    public void onCanceled() {
      post(new Runnable() {
        @Override
        public void run() {
          PurchaseCanceled();
        }
      });
    }

    @Override
    public void onPurchases(final List<Map<Object, Object>> purchases) {
      post(new Runnable() {
        @Override
        public void run() {
          PurchasesReceived((YailList) yail(purchases));
        }
      });
    }

    @Override
    public void onConsumed(final String purchaseToken) {
      post(new Runnable() {
        @Override
        public void run() {
          PurchaseConsumed(purchaseToken);
        }
      });
    }

    @Override
    public void onAcknowledged(final String purchaseToken) {
      post(new Runnable() {
        @Override
        public void run() {
          PurchaseAcknowledged(purchaseToken);
        }
      });
    }
  };

  @Override
  public void onDestroy() {
    Disconnect();
  }
}
