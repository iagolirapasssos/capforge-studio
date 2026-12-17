// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.UsesActivities;
import com.google.appinventor.components.annotations.UsesApplicationMetadata;
import com.google.appinventor.components.annotations.UsesBroadcastReceivers;
import com.google.appinventor.components.annotations.UsesContentProviders;
import com.google.appinventor.components.annotations.UsesLibraries;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.annotations.UsesServices;
import com.google.appinventor.components.annotations.androidmanifest.ActivityElement;
import com.google.appinventor.components.annotations.androidmanifest.MetaDataElement;
import com.google.appinventor.components.annotations.androidmanifest.ProviderElement;
import com.google.appinventor.components.annotations.androidmanifest.ReceiverElement;
import com.google.appinventor.components.annotations.androidmanifest.ServiceElement;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.YailList;
import com.google.appinventor.components.runtime.vision.VisionLibraries;
import com.google.appinventor.components.runtime.vision.VisionSdk;

import java.util.List;
import java.util.Map;

/**
 * Reads printed text (Latin letters) in a picture, on the phone.
 */
@DesignerComponent(version = YaVersion.TEXTRECOGNIZER_COMPONENT_VERSION,
    description = "Reads printed text in a picture (Latin letters: Portuguese, English, Spanish and "
        + "others), on the phone and without a server. Give <code>Recognize</code> a picture "
        + "from the Camera, the ImagePicker or the media; <code>TextRecognized</code> gives the "
        + "whole text and each block with its position. Uses Google ML Kit on Android and "
        + "Apple Vision on iOS.",
    category = ComponentCategory.COMPUTERVISION,
    nonVisible = true,
    androidMinSdk = 23,
    iconName = "images/textRecognizer.svg")
@SimpleObject
// Google ML Kit, downloaded by each build. Everything below comes from ML Kit's own
// manifests; prepare.py stops the build when a new ML Kit declares something new.
@UsesLibraries(libraries = VisionLibraries.LIST)
@UsesPermissions({"android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"})
@UsesApplicationMetadata(metaDataElements = {
    @MetaDataElement(name = "com.google.android.gms.version",
        value = "@integer/google_play_services_version")})
@UsesActivities(activities = {
    @ActivityElement(name = "com.google.android.gms.common.api.GoogleApiActivity",
        exported = "false", theme = "@android:style/Theme.Translucent.NoTitleBar")})
@UsesContentProviders(providers = {
    @ProviderElement(name = "com.google.mlkit.common.internal.MlKitInitProvider",
        authorities = "%packageName%.mlkitinitprovider", exported = "false", initOrder = "99")})
@UsesServices(services = {
    @ServiceElement(name = "com.google.mlkit.common.internal.MlKitComponentDiscoveryService",
        exported = "false", directBootAware = "true",
        metaDataElements = {
            @MetaDataElement(name = "com.google.firebase.components:com.google.mlkit.common.internal.CommonComponentRegistrar",
                value = "com.google.firebase.components.ComponentRegistrar"),
            @MetaDataElement(name = "com.google.firebase.components:com.google.mlkit.vision.common.internal.VisionCommonRegistrar",
                value = "com.google.firebase.components.ComponentRegistrar"),
            @MetaDataElement(name = "com.google.firebase.components:com.google.mlkit.vision.vkp.VkpRegistrar",
                value = "com.google.firebase.components.ComponentRegistrar"),
            @MetaDataElement(name = "com.google.firebase.components:com.google.mlkit.vision.text.internal.TextRegistrar",
                value = "com.google.firebase.components.ComponentRegistrar"),
            @MetaDataElement(name = "com.google.firebase.components:com.google.mlkit.vision.face.internal.FaceRegistrar",
                value = "com.google.firebase.components.ComponentRegistrar"),
            @MetaDataElement(name = "com.google.firebase.components:com.google.mlkit.vision.barcode.internal.BarcodeRegistrar",
                value = "com.google.firebase.components.ComponentRegistrar"),
            @MetaDataElement(name = "com.google.firebase.components:com.google.mlkit.vision.label.defaults.internal.BundledLabelRegistrar",
                value = "com.google.firebase.components.ComponentRegistrar")}),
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
public final class TextRecognizer extends VisionBase {

  public TextRecognizer(ComponentContainer container) {
    super(container, "TextRecognizer");
  }

  /**
   * Reads the text in a picture. The result comes in TextRecognized.
   *
   * @param image a picture: an asset name, a file, or what the Camera or ImagePicker returned
   */
  @SimpleFunction(description = "Reads the text in a picture (an asset, a file, or what the "
      + "Camera or ImagePicker returned). The result comes in TextRecognized.")
  public void Recognize(String image) {
    analyze(image, new Job() {
      @Override
      public void run(VisionSdk sdk, Bitmap bitmap, VisionSdk.Result result) {
        sdk.recognizeText(bitmap, result);
      }
    }, new VisionSdk.Result() {
      @Override
      public void onResult(List<Map<String, Object>> items, String text) {
        TextRecognized(text, dictionaries(items));
      }

      @Override
      public void onError(String message) {
        ErrorOccurred(message);
      }
    });
  }

  /**
   * The text found in the picture.
   *
   * @param text all the text, one block per line
   * @param blocks a list of dictionaries with text, left, top, width and height (in pixels of
   *     the picture)
   */
  @SimpleEvent(description = "The text found in the picture: all of it in text, and each block "
      + "as a dictionary with text, left, top, width and height (pixels of the picture). The "
      + "text is empty when the picture has none.")
  public void TextRecognized(String text, YailList blocks) {
    EventDispatcher.dispatchEvent(this, "TextRecognized", text, blocks);
  }
}
