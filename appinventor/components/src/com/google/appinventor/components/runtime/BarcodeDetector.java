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
 * Reads QR codes and barcodes in a picture, on the phone.
 */
@DesignerComponent(version = YaVersion.BARCODEDETECTOR_COMPONENT_VERSION,
    description = "Reads QR codes and barcodes (EAN, UPC, Code 128, Data Matrix, PDF417, Aztec and others) "
        + "in a picture, on the phone and without a server or another app. "
        + "<code>BarcodesDetected</code> gives each value and its format. Uses Google ML Kit on "
        + "Android and Apple Vision on iOS.",
    category = ComponentCategory.COMPUTERVISION,
    nonVisible = true,
    androidMinSdk = 23,
    iconName = "images/barcodeDetector.svg")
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
public final class BarcodeDetector extends VisionBase {

  public BarcodeDetector(ComponentContainer container) {
    super(container, "BarcodeDetector");
  }

  /**
   * Reads the codes in a picture. The result comes in BarcodesDetected.
   *
   * @param image a picture: an asset name, a file, or what the Camera or ImagePicker returned
   */
  @SimpleFunction(description = "Reads the QR codes and barcodes in a picture (an asset, a "
      + "file, or what the Camera or ImagePicker returned). The result comes in "
      + "BarcodesDetected.")
  public void Detect(String image) {
    analyze(image, new Job() {
      @Override
      public void run(VisionSdk sdk, Bitmap bitmap, VisionSdk.Result result) {
        sdk.detectBarcodes(bitmap, result);
      }
    }, new VisionSdk.Result() {
      @Override
      public void onResult(List<Map<String, Object>> items, String text) {
        BarcodesDetected(column(items, "value"), column(items, "format"), dictionaries(items));
      }

      @Override
      public void onError(String message) {
        ErrorOccurred(message);
      }
    });
  }

  /**
   * The codes found in the picture.
   *
   * @param values the text of each code
   * @param formats the format of each code, like QR_CODE or EAN_13
   * @param codes a list of dictionaries with value, format, left, top, width and height
   */
  @SimpleEvent(description = "The codes found in the picture: the text of each in values, its "
      + "format (QR_CODE, EAN_13, CODE_128...) in formats, and both with the position in codes. "
      + "The lists are empty when the picture has no code.")
  public void BarcodesDetected(YailList values, YailList formats, YailList codes) {
    EventDispatcher.dispatchEvent(this, "BarcodesDetected", values, formats, codes);
  }
}
