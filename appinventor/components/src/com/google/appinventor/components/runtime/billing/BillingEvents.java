// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.billing;

import java.util.List;
import java.util.Map;

/** What the Play Billing bridge reports back to the InAppBilling component. */
public interface BillingEvents {
  void onConnected();

  void onDisconnected();

  void onError(String action, int code, String message);

  void onProducts(List<Map<Object, Object>> products);

  void onPurchaseUpdated(Map<Object, Object> purchase);

  void onCanceled();

  void onPurchases(List<Map<Object, Object>> purchases);

  void onConsumed(String purchaseToken);

  void onAcknowledged(String purchaseToken);
}
