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
* [StartIoBanner](#StartIoBanner)
* [StartIoInterstitial](#StartIoInterstitial)
* [UnityBanner](#UnityBanner)
* [UnityInterstitial](#UnityInterstitial)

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

## StartIoBanner  {#StartIoBanner}

A banner ad from Start.io. Set AppId from your Start.io account and leave TestMode on while you test.



### Properties  {#StartIoBanner-Properties}

{:.properties}

{:id="StartIoBanner.AdSize" .text} *AdSize*
: The size of the ad.

{:id="StartIoBanner.AppId" .text} *AppId*
: The App ID from your Start.io account (portal.start.io).

{:id="StartIoBanner.AutoLoad" .boolean} *AutoLoad*
: When true, the banner loads an ad as soon as the screen opens.

{:id="StartIoBanner.BorderColor" .color} *BorderColor*
: Specifies the color of the `StartIoBanner`'s border.

{:id="StartIoBanner.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `StartIoBanner`'s border, in pixels. 0 means no border.

{:id="StartIoBanner.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `StartIoBanner`'s corners, in pixels. 0 means square corners.

{:id="StartIoBanner.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `StartIoBanner`, in pixels. 0 means no shadow.

{:id="StartIoBanner.Height" .number .bo} *Height*
: Specifies the `StartIoBanner`'s vertical height, measured in pixels.

{:id="StartIoBanner.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `StartIoBanner`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="StartIoBanner.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="StartIoBanner.TestMode" .boolean} *TestMode*
: When true, Start.io sends test ads. Keep it on while you build and test the app.

{:id="StartIoBanner.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="StartIoBanner.Visible" .boolean} *Visible*
: Specifies whether the `StartIoBanner` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `StartIoBanner` is showing and `false`{:.logic.block} if hidden.

{:id="StartIoBanner.Width" .number .bo} *Width*
: Specifies the horizontal width of the `StartIoBanner`, measured in pixels.

{:id="StartIoBanner.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `StartIoBanner` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="StartIoBanner.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `StartIoBanner`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#StartIoBanner-Events}

{:.events}

{:id="StartIoBanner.AdClicked"} AdClicked()
: The user tapped the ad.

{:id="StartIoBanner.AdFailedToLoad"} AdFailedToLoad(*errorCode*{:.number},*message*{:.text})
: No ad could be loaded. errorCode 3 means there was no ad to show right now, which is common for new apps.

{:id="StartIoBanner.AdLoaded"} AdLoaded()
: An ad was loaded and is shown.

### Methods  {#StartIoBanner-Methods}

{:.methods}

{:id="StartIoBanner.LoadAd" class="method"} <i/> LoadAd()
: Loads a new ad into the banner. AdLoaded or AdFailedToLoad tells you how it went.

## StartIoInterstitial  {#StartIoInterstitial}

A full-screen ad from Start.io: Interstitial, Video or Rewarded. Set AppId, call LoadAd, then ShowAd after AdLoaded.



### Properties  {#StartIoInterstitial-Properties}

{:.properties}

{:id="StartIoInterstitial.AdType" .text} *AdType*
: The kind of full-screen ad: Interstitial or Rewarded (a video that gives a reward in UserEarnedReward when it is watched to the end).

{:id="StartIoInterstitial.AppId" .text} *AppId*
: The App ID from your Start.io account (portal.start.io).

{:id="StartIoInterstitial.IsLoaded" .boolean .ro .bo} *IsLoaded*
: Whether an ad is loaded and ready for ShowAd.

{:id="StartIoInterstitial.TestMode" .boolean} *TestMode*
: When true, test ads are shown. Keep it on while you build and test the app.

### Events  {#StartIoInterstitial-Events}

{:.events}

{:id="StartIoInterstitial.AdClicked"} AdClicked()
: The user tapped the ad.

{:id="StartIoInterstitial.AdDismissed"} AdDismissed()
: The user closed the ad and is back in the app.

{:id="StartIoInterstitial.AdFailedToLoad"} AdFailedToLoad(*errorCode*{:.number},*message*{:.text})
: No ad could be loaded. errorCode 3 means there was no ad to show right now, which is common for new apps.

{:id="StartIoInterstitial.AdFailedToShow"} AdFailedToShow(*message*{:.text})
: The ad could not be shown.

{:id="StartIoInterstitial.AdLoaded"} AdLoaded()
: An ad was loaded and ShowAd can show it.

{:id="StartIoInterstitial.AdShown"} AdShown()
: The ad is on the screen.

{:id="StartIoInterstitial.UserEarnedReward"} UserEarnedReward(*rewardType*{:.text},*amount*{:.number})
: A Rewarded ad was watched to the end: give the reward now.

### Methods  {#StartIoInterstitial-Methods}

{:.methods}

{:id="StartIoInterstitial.LoadAd" class="method"} <i/> LoadAd()
: Loads an ad. AdLoaded or AdFailedToLoad tells you how it went. Load it a little before you want to show it.

{:id="StartIoInterstitial.ShowAd" class="method"} <i/> ShowAd()
: Shows the loaded ad over the app. AdShown, AdDismissed or AdFailedToShow tell you what happened.

## UnityBanner  {#UnityBanner}

A banner ad from Unity Ads. Set GameId and PlacementId from the Unity dashboard and leave TestMode on while you test.



### Properties  {#UnityBanner-Properties}

{:.properties}

{:id="UnityBanner.AdSize" .text} *AdSize*
: The size of the ad.

{:id="UnityBanner.AutoLoad" .boolean} *AutoLoad*
: When true, the banner loads an ad as soon as the screen opens.

{:id="UnityBanner.BorderColor" .color} *BorderColor*
: Specifies the color of the `UnityBanner`'s border.

{:id="UnityBanner.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `UnityBanner`'s border, in pixels. 0 means no border.

{:id="UnityBanner.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `UnityBanner`'s corners, in pixels. 0 means square corners.

{:id="UnityBanner.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `UnityBanner`, in pixels. 0 means no shadow.

{:id="UnityBanner.GameId" .text} *GameId*
: The Android Game ID from the Unity dashboard (Monetization, Ad Units).

{:id="UnityBanner.Height" .number .bo} *Height*
: Specifies the `UnityBanner`'s vertical height, measured in pixels.

{:id="UnityBanner.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `UnityBanner`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="UnityBanner.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="UnityBanner.PlacementId" .text} *PlacementId*
: The banner placement (Ad Unit ID) from the Unity dashboard, such as Banner_Android.

{:id="UnityBanner.TestMode" .boolean} *TestMode*
: When true, Unity sends test ads. Keep it on while you build and test the app.

{:id="UnityBanner.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="UnityBanner.Visible" .boolean} *Visible*
: Specifies whether the `UnityBanner` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `UnityBanner` is showing and `false`{:.logic.block} if hidden.

{:id="UnityBanner.Width" .number .bo} *Width*
: Specifies the horizontal width of the `UnityBanner`, measured in pixels.

{:id="UnityBanner.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `UnityBanner` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="UnityBanner.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `UnityBanner`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#UnityBanner-Events}

{:.events}

{:id="UnityBanner.AdClicked"} AdClicked()
: The user tapped the ad.

{:id="UnityBanner.AdFailedToLoad"} AdFailedToLoad(*errorCode*{:.number},*message*{:.text})
: No ad could be loaded. errorCode 3 means there was no ad to show right now, which is common for new apps.

{:id="UnityBanner.AdLoaded"} AdLoaded()
: An ad was loaded and is shown.

### Methods  {#UnityBanner-Methods}

{:.methods}

{:id="UnityBanner.LoadAd" class="method"} <i/> LoadAd()
: Loads a new ad into the banner. AdLoaded or AdFailedToLoad tells you how it went.

## UnityInterstitial  {#UnityInterstitial}

A full-screen ad from Unity Ads: Interstitial or Rewarded. Set GameId, call LoadAd, then ShowAd after AdLoaded.



### Properties  {#UnityInterstitial-Properties}

{:.properties}

{:id="UnityInterstitial.AdType" .text} *AdType*
: The kind of full-screen ad: Interstitial or Rewarded (a video that gives a reward in UserEarnedReward when it is watched to the end).

{:id="UnityInterstitial.GameId" .text} *GameId*
: The Android Game ID from the Unity dashboard (Monetization, Ad Units).

{:id="UnityInterstitial.IsLoaded" .boolean .ro .bo} *IsLoaded*
: Whether an ad is loaded and ready for ShowAd.

{:id="UnityInterstitial.PlacementId" .text} *PlacementId*
: The placement (Ad Unit ID) from the Unity dashboard. Empty uses Interstitial_Android or Rewarded_Android, Unity's default units.

{:id="UnityInterstitial.TestMode" .boolean} *TestMode*
: When true, test ads are shown. Keep it on while you build and test the app.

### Events  {#UnityInterstitial-Events}

{:.events}

{:id="UnityInterstitial.AdClicked"} AdClicked()
: The user tapped the ad.

{:id="UnityInterstitial.AdDismissed"} AdDismissed()
: The user closed the ad and is back in the app.

{:id="UnityInterstitial.AdFailedToLoad"} AdFailedToLoad(*errorCode*{:.number},*message*{:.text})
: No ad could be loaded. errorCode 3 means there was no ad to show right now, which is common for new apps.

{:id="UnityInterstitial.AdFailedToShow"} AdFailedToShow(*message*{:.text})
: The ad could not be shown.

{:id="UnityInterstitial.AdLoaded"} AdLoaded()
: An ad was loaded and ShowAd can show it.

{:id="UnityInterstitial.AdShown"} AdShown()
: The ad is on the screen.

{:id="UnityInterstitial.UserEarnedReward"} UserEarnedReward(*rewardType*{:.text},*amount*{:.number})
: A Rewarded ad was watched to the end: give the reward now.

### Methods  {#UnityInterstitial-Methods}

{:.methods}

{:id="UnityInterstitial.LoadAd" class="method"} <i/> LoadAd()
: Loads an ad. AdLoaded or AdFailedToLoad tells you how it went. Load it a little before you want to show it.

{:id="UnityInterstitial.ShowAd" class="method"} <i/> ShowAd()
: Shows the loaded ad over the app. AdShown, AdDismissed or AdFailedToShow tell you what happened.
