---
layout: documentation
title: Ads
---

[&laquo; Back to index](index.html)
# Ads

Table of Contents:

* [AdMobBanner](#AdMobBanner)
* [AdMobInterstitial](#AdMobInterstitial)
* [AdMobRewarded](#AdMobRewarded)

## AdMobBanner  {#AdMobBanner}

A banner ad from Google AdMob, shown inside the screen like any other component.



### Properties  {#AdMobBanner-Properties}

{:.properties}

{:id="AdMobBanner.AdSize" .text} *AdSize*
: The size of the banner: Adaptive, Banner, LargeBanner, MediumRectangle, FullBanner or Leaderboard.

{:id="AdMobBanner.AdUnitId" .text} *AdUnitId*
: The ad unit ID from your AdMob account, like ca-app-pub-1234567890123456/1234567890.

{:id="AdMobBanner.AutoLoad" .boolean} *AutoLoad*
: When true, the banner loads an ad as soon as the screen opens.

{:id="AdMobBanner.BorderColor" .color} *BorderColor*
: Specifies the color of the `AdMobBanner`'s border.

{:id="AdMobBanner.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `AdMobBanner`'s border, in pixels. 0 means no border.

{:id="AdMobBanner.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `AdMobBanner`'s corners, in pixels. 0 means square corners.

{:id="AdMobBanner.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `AdMobBanner`, in pixels. 0 means no shadow.

{:id="AdMobBanner.Height" .number .bo} *Height*
: Specifies the `AdMobBanner`'s vertical height, measured in pixels.

{:id="AdMobBanner.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `AdMobBanner`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="AdMobBanner.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="AdMobBanner.TestMode" .boolean} *TestMode*
: When true, Google's test ads are shown instead of your own ad unit. Keep it on while you build and test the app.

{:id="AdMobBanner.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="AdMobBanner.Visible" .boolean} *Visible*
: Specifies whether the `AdMobBanner` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `AdMobBanner` is showing and `false`{:.logic.block} if hidden.

{:id="AdMobBanner.Width" .number .bo} *Width*
: Specifies the horizontal width of the `AdMobBanner`, measured in pixels.

{:id="AdMobBanner.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `AdMobBanner` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="AdMobBanner.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `AdMobBanner`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#AdMobBanner-Events}

{:.events}

{:id="AdMobBanner.AdClicked"} AdClicked()
: The user tapped the ad.

{:id="AdMobBanner.AdClosed"} AdClosed()
: The user came back to the app from the page the ad opened.

{:id="AdMobBanner.AdFailedToLoad"} AdFailedToLoad(*errorCode*{:.number},*message*{:.text})
: No ad could be loaded. errorCode 3 means AdMob had no ad to show right now, which is common for new ad units.

{:id="AdMobBanner.AdLoaded"} AdLoaded()
: An ad was loaded and can be shown.

{:id="AdMobBanner.AdOpened"} AdOpened()
: The ad opened a page over the app.

### Methods  {#AdMobBanner-Methods}

{:.methods}

{:id="AdMobBanner.LoadAd" class="method"} <i/> LoadAd()
: Loads a new ad into the banner. AdLoaded or AdFailedToLoad tells you how it went.

## AdMobInterstitial  {#AdMobInterstitial}

A full-screen ad from Google AdMob, shown between two parts of the app.



### Properties  {#AdMobInterstitial-Properties}

{:.properties}

{:id="AdMobInterstitial.AdUnitId" .text} *AdUnitId*
: The ad unit ID from your AdMob account, like ca-app-pub-1234567890123456/1234567890.

{:id="AdMobInterstitial.IsLoaded" .boolean .ro .bo} *IsLoaded*
: True when an ad is loaded and ShowAd can show it.

{:id="AdMobInterstitial.TestMode" .boolean} *TestMode*
: When true, Google's test ads are shown instead of your own ad unit. Keep it on while you build and test the app.

### Events  {#AdMobInterstitial-Events}

{:.events}

{:id="AdMobInterstitial.AdClicked"} AdClicked()
: The user tapped the ad.

{:id="AdMobInterstitial.AdClosed"} AdClosed()
: The user closed the ad and is back in the app.

{:id="AdMobInterstitial.AdFailedToLoad"} AdFailedToLoad(*errorCode*{:.number},*message*{:.text})
: No ad could be loaded. errorCode 3 means AdMob had no ad to show right now, which is common for new ad units.

{:id="AdMobInterstitial.AdFailedToShow"} AdFailedToShow(*message*{:.text})
: The ad could not be shown.

{:id="AdMobInterstitial.AdLoaded"} AdLoaded()
: An ad was loaded and can be shown.

{:id="AdMobInterstitial.AdShown"} AdShown()
: The ad now covers the screen.

### Methods  {#AdMobInterstitial-Methods}

{:.methods}

{:id="AdMobInterstitial.LoadAd" class="method"} <i/> LoadAd()
: Loads an interstitial ad. Call ShowAd after AdLoaded, at a natural pause in the app, like between two levels.

{:id="AdMobInterstitial.ShowAd" class="method"} <i/> ShowAd()
: Shows the loaded ad over the whole screen. Does nothing and fires AdFailedToShow when no ad is loaded yet.

## AdMobRewarded  {#AdMobRewarded}

A full-screen ad from Google AdMob that gives the user a reward for watching it.



### Properties  {#AdMobRewarded-Properties}

{:.properties}

{:id="AdMobRewarded.AdUnitId" .text} *AdUnitId*
: The ad unit ID from your AdMob account, like ca-app-pub-1234567890123456/1234567890.

{:id="AdMobRewarded.IsLoaded" .boolean .ro .bo} *IsLoaded*
: True when an ad is loaded and ShowAd can show it.

{:id="AdMobRewarded.TestMode" .boolean} *TestMode*
: When true, Google's test ads are shown instead of your own ad unit. Keep it on while you build and test the app.

### Events  {#AdMobRewarded-Events}

{:.events}

{:id="AdMobRewarded.AdClicked"} AdClicked()
: The user tapped the ad.

{:id="AdMobRewarded.AdClosed"} AdClosed()
: The user closed the ad and is back in the app.

{:id="AdMobRewarded.AdFailedToLoad"} AdFailedToLoad(*errorCode*{:.number},*message*{:.text})
: No ad could be loaded. errorCode 3 means AdMob had no ad to show right now, which is common for new ad units.

{:id="AdMobRewarded.AdFailedToShow"} AdFailedToShow(*message*{:.text})
: The ad could not be shown.

{:id="AdMobRewarded.AdLoaded"} AdLoaded()
: An ad was loaded and can be shown.

{:id="AdMobRewarded.AdShown"} AdShown()
: The ad now covers the screen.

{:id="AdMobRewarded.UserEarnedReward"} UserEarnedReward(*rewardType*{:.text},*amount*{:.number})
: The user watched the ad long enough to earn the reward. Give the reward here, for example extra lives or coins.

### Methods  {#AdMobRewarded-Methods}

{:.methods}

{:id="AdMobRewarded.LoadAd" class="method"} <i/> LoadAd()
: Loads an rewarded ad. Call ShowAd after AdLoaded, at a natural pause in the app, like between two levels.

{:id="AdMobRewarded.ShowAd" class="method"} <i/> ShowAd()
: Shows the loaded ad over the whole screen. Does nothing and fires AdFailedToShow when no ad is loaded yet.
