// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;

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
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.YailList;
import com.google.appinventor.components.runtime.vision.VisionLibraries;
import com.google.appinventor.components.runtime.vision.VisionSdk;

import java.util.List;
import java.util.Map;

/**
 * Says what is in a picture, on the phone.
 */
@DesignerComponent(version = YaVersion.IMAGELABELER_COMPONENT_VERSION,
    description = "Says what is in a picture (a dog, food, a car, a beach...), on the phone and without a "
        + "server. <code>LabelsReceived</code> gives the labels in English, the most likely "
        + "first, each with its confidence. Uses Google ML Kit on Android and Apple Vision on "
        + "iOS; the two can give different labels for the same picture.",
    category = ComponentCategory.COMPUTERVISION,
    nonVisible = true,
    androidMinSdk = 23,
    iconName = "images/imageLabeler.svg")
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
public final class ImageLabeler extends VisionBase {
  private float minConfidence = 0.5f;
  private int maxResults = 5;

  public ImageLabeler(ComponentContainer container) {
    super(container, "ImageLabeler");
  }

  /**
   * Labels with less confidence than this (from 0 to 1) are left out.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT,
      defaultValue = "0.5")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void MinConfidence(float confidence) {
    minConfidence = Math.max(0f, Math.min(1f, confidence));
  }

  @SimpleProperty(description = "Labels with less confidence than this (from 0 to 1) are left "
      + "out.")
  public float MinConfidence() {
    return minConfidence;
  }

  /**
   * The most labels to give. 0 gives all of them.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "5")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void MaxResults(int count) {
    maxResults = Math.max(0, count);
  }

  @SimpleProperty(description = "The most labels to give. 0 gives all of them.")
  public int MaxResults() {
    return maxResults;
  }

  /**
   * Says what is in a picture. The result comes in LabelsReceived.
   *
   * @param image a picture: an asset name, a file, or what the Camera or ImagePicker returned
   */
  @SimpleFunction(description = "Says what is in a picture (an asset, a file, or what the "
      + "Camera or ImagePicker returned). The result comes in LabelsReceived.")
  public void Label(String image) {
    final float min = minConfidence;
    final int max = maxResults;
    analyze(image, new Job() {
      @Override
      public void run(VisionSdk sdk, Bitmap bitmap, VisionSdk.Result result) {
        sdk.labelImage(bitmap, min, max, result);
      }
    }, new VisionSdk.Result() {
      @Override
      public void onResult(List<Map<String, Object>> items, String text) {
        LabelsReceived(column(items, "label"), column(items, "confidence"));
      }

      @Override
      public void onError(String message) {
        ErrorOccurred(message);
      }
    });
  }

  /**
   * What is in the picture.
   *
   * @param labels the labels, in English, the most likely first
   * @param confidences the confidence of each label, from 0 to 1
   */
  @SimpleEvent(description = "What is in the picture: the labels in English, the most likely "
      + "first, and the confidence of each (from 0 to 1).")
  public void LabelsReceived(YailList labels, YailList confidences) {
    EventDispatcher.dispatchEvent(this, "LabelsReceived", labels, confidences);
  }
}
