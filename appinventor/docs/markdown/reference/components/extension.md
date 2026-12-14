---
layout: documentation
title: Extension
---

[&laquo; Back to index](index.html)
# Extension

Table of Contents:

* [DeviceInfo](#DeviceInfo)
* [Haptics](#Haptics)

## DeviceInfo  {#DeviceInfo}

Component for DeviceInfo



### Properties  {#DeviceInfo-Properties}

{:.properties}

{:id="DeviceInfo.Language" .text .ro .bo} *Language*
: The phone's language code, such as pt or en.

{:id="DeviceInfo.Model" .text .ro .bo} *Model*
: The phone's model, such as Pixel 8 or iPhone.

{:id="DeviceInfo.Platform" .text .ro .bo} *Platform*
: Android or iOS.

{:id="DeviceInfo.SystemVersion" .text .ro .bo} *SystemVersion*
: The version of the operating system, such as 14 or 17.4.

### Events  {#DeviceInfo-Events}

{:.events}
None


### Methods  {#DeviceInfo-Methods}

{:.methods}

{:id="DeviceInfo.Summary" class="method returns text"} <i/> Summary()
: One line that describes the phone.

## Haptics  {#Haptics}

Component for Haptics



### Properties  {#Haptics-Properties}

{:.properties}
None


### Events  {#Haptics-Events}

{:.events}
None


### Methods  {#Haptics-Methods}

{:.methods}

{:id="Haptics.Impact" class="method"} <i/> Impact()
: A stronger tap, to confirm an action.

{:id="Haptics.Tap" class="method"} <i/> Tap()
: A short, light tap, as when a button is pressed.

{:id="Haptics.Vibrate" class="method"} <i/> Vibrate(*milliseconds*{:.number})
: Vibrates for the given milliseconds.
