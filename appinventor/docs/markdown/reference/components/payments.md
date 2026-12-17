---
layout: documentation
title: Payments
---

[&laquo; Back to index](index.html)
# Payments

Table of Contents:

* [InAppBilling](#InAppBilling)

## InAppBilling  {#InAppBilling}

Sells products and subscriptions with Google Play Billing.



### Properties  {#InAppBilling-Properties}

{:.properties}

{:id="InAppBilling.AutoAcknowledge" .boolean} *AutoAcknowledge*
: When true, a purchase is acknowledged as soon as it is paid. Google Play refunds a purchase that is not acknowledged within 3 days.

{:id="InAppBilling.IsConnected" .boolean .ro .bo} *IsConnected*
: True when the app is connected to Google Play Billing.

### Events  {#InAppBilling-Events}

{:.events}

{:id="InAppBilling.BillingError"} BillingError(*action*{:.text},*code*{:.number},*message*{:.text})
: Something went wrong. action is the block that failed, code is Google Play's response code (7 means the user already owns the product, 3 means Google Play Billing is not available on this device) and message says more.

{:id="InAppBilling.Connected"} Connected()
: The app is connected to Google Play Billing.

{:id="InAppBilling.Disconnected"} Disconnected()
: The connection to Google Play Billing was lost. It comes back by itself when the next block needs it.

{:id="InAppBilling.ProductsReceived"} ProductsReceived(*products*{:.list})
: The products asked for with QueryProducts or QuerySubscriptions. Each one is a dictionary with ProductId, Type, Title, Name, Description, Price, PriceMicros, Currency and, for subscriptions, Offers (BasePlanId, OfferId, Price, BillingPeriod, Phases). A product ID that Google Play does not know is left out.

{:id="InAppBilling.PurchaseAcknowledged"} PurchaseAcknowledged(*purchaseToken*{:.text})
: A purchase was acknowledged, so Google Play will not refund it.

{:id="InAppBilling.PurchaseCanceled"} PurchaseCanceled()
: The user closed the purchase screen without buying.

{:id="InAppBilling.PurchaseCompleted"} PurchaseCompleted(*productId*{:.text},*purchase*{:.dictionary})
: The user paid. Give them what they bought, then call Consume for products they can buy again. purchase is a dictionary with ProductId, PurchaseToken, OrderId, PurchaseTime, State, Acknowledged, AutoRenewing, Quantity, OriginalJson and Signature.

{:id="InAppBilling.PurchaseConsumed"} PurchaseConsumed(*purchaseToken*{:.text})
: A purchase was consumed and the product can be bought again.

{:id="InAppBilling.PurchasePending"} PurchasePending(*productId*{:.text},*purchase*{:.dictionary})
: The user chose a payment that finishes later, like cash at a store. Do not give them the product yet: it comes in PurchaseCompleted or RestorePurchases once it is paid.

{:id="InAppBilling.PurchasesReceived"} PurchasesReceived(*purchases*{:.list})
: Everything the user owns, from RestorePurchases: a list of purchase dictionaries. Check State: only "purchased" ones are paid.

### Methods  {#InAppBilling-Methods}

{:.methods}

{:id="InAppBilling.Acknowledge" class="method"} <i/> Acknowledge(*purchaseToken*{:.text})
: Acknowledges a purchase. Only needed when AutoAcknowledge is off: Google Play refunds a purchase that is not acknowledged within 3 days.

{:id="InAppBilling.Buy" class="method"} <i/> Buy(*productId*{:.text})
: Opens Google Play's purchase screen for a one-time product. The result comes in PurchaseCompleted, PurchasePending, PurchaseCanceled or BillingError.

{:id="InAppBilling.Connect" class="method"} <i/> Connect()
: Connects to Google Play Billing. Call it once, for example when the screen opens, and wait for Connected before the other blocks.

{:id="InAppBilling.Consume" class="method"} <i/> Consume(*purchaseToken*{:.text})
: Uses up a purchase so the user can buy the product again, like coins or lives. Give the PurchaseToken of the purchase, after you gave the user what they bought. Do not consume a full version or a subscription.

{:id="InAppBilling.Disconnect" class="method"} <i/> Disconnect()
: Closes the connection to Google Play Billing.

{:id="InAppBilling.OpenSubscriptionManagement" class="method"} <i/> OpenSubscriptionManagement(*productId*{:.text})
: Opens the Google Play page where the user can cancel or change a subscription. Leave productId empty to open the list of all subscriptions.

{:id="InAppBilling.QueryProducts" class="method"} <i/> QueryProducts(*productIds*{:.list})
: Asks Google Play for the name, description and price of the one-time products with these IDs. The answer comes in ProductsReceived.

{:id="InAppBilling.QuerySubscriptions" class="method"} <i/> QuerySubscriptions(*productIds*{:.list})
: Asks Google Play for the name, plans and prices of the subscriptions with these IDs. The answer comes in ProductsReceived.

{:id="InAppBilling.RestorePurchases" class="method"} <i/> RestorePurchases()
: Asks Google Play for everything the user owns: one-time products not consumed yet and active subscriptions. The answer comes in PurchasesReceived. Call it when the app starts, after Connected.

{:id="InAppBilling.Subscribe" class="method"} <i/> Subscribe(*productId*{:.text},*basePlanId*{:.text})
: Opens Google Play's purchase screen for a subscription. basePlanId picks the plan, like monthly or yearly; leave it empty to use the first plan. A free trial or intro offer of that plan is used when the user can get it.
