// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import android.util.Log;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesPermissions;

import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;

import com.google.appinventor.components.runtime.util.AiService;
import com.google.appinventor.components.runtime.util.AsynchUtil;
import com.google.appinventor.components.runtime.util.ErrorMessages;
import com.google.appinventor.components.runtime.util.FileUtil;
import com.google.appinventor.components.runtime.util.MediaUtil;
import com.google.appinventor.components.runtime.util.YailList;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;

/**
 * The ImageBot makes and edits pictures with the newest image models: OpenAI's gpt-image
 * models and Google's Gemini image models (Nano Banana). It uses your own API key, set in
 * the ApiKey property, and calls the provider straight from the phone.
 */
@SimpleObject
@DesignerComponent(
    version = YaVersion.IMAGEBOT_COMPONENT_VERSION,
    description = "Makes and edits pictures with OpenAI gpt-image or Google Nano Banana models, "
        + "using your own API key.",
    iconName = "images/paintpalette.png",
    nonVisible = true,
    category = ComponentCategory.ARTIFICIALINTELLIGENCE,
    androidMinSdk = 9
)
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public class ImageBot extends AndroidNonvisibleComponent {
  public static final String LOG_TAG = ImageBot.class.getSimpleName();

  private String apiKey = "";
  private String model = "gpt-image-2.6-sunburst";
  private String size = "auto";
  private String serviceUrl = "";
  private boolean invert = true;
  private volatile boolean busy = false;
  private String lastText = "";

  public ImageBot(ComponentContainer container) {
    super(container.$form());
  }

  // region Properties

  /**
   * Your API key from OpenAI (for gpt-image models) or Google AI Studio (for Gemini models).
   * Anyone who opens the app file can read it, so use a key with a spending limit.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING)
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void ApiKey(String apiKey) {
    this.apiKey = apiKey == null ? "" : apiKey.trim();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, userVisible = false)
  public String ApiKey() {
    return apiKey;
  }

  /**
   * The picture model to use. gpt-image models use an OpenAI key; gemini models
   * (Nano Banana) use a Google AI Studio key.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "gpt-image-2.6-sunburst",
      editorArgs = {"gpt-image-2.6-sunburst", "gpt-image-2.6-flare", "gpt-image-2.5-sunburst",
          "gpt-image-2.5-flare", "gemini-nano-banana-2.1", "gemini-nano-banana-3",
          "gemini-3.1-flash-image", "gemini-3-pro-image", "gemini-3.1-flash-lite-image"})
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void Model(String model) {
    this.model = model == null || model.trim().isEmpty() ? AiService.allImageModels()[0]
        : model.trim();
  }

  @SimpleProperty(description = "The picture model to use.")
  public String Model() {
    return model;
  }

  /** Who serves the chosen model: chatgpt or gemini. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Who serves the chosen model: chatgpt or gemini.")
  public String Provider() {
    return AiService.imageProvider(model);
  }

  /**
   * The size of the picture. For gpt-image models use auto, 1024x1024, 1536x1024 or
   * 1024x1536. For Gemini models use a shape such as 1:1, 16:9, 9:16, 4:3 or 3:4.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "auto",
      editorArgs = {"auto", "1024x1024", "1536x1024", "1024x1536", "1:1", "16:9", "9:16", "4:3",
          "3:4"})
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void Size(String size) {
    String s = size == null ? "" : size.trim();
    if (s.matches("\\d+")) {
      // Projects from before version 3 kept a number such as 256 or 512.
      s = Integer.parseInt(s) > 1024 ? "1536x1024" : "1024x1024";
    }
    this.size = s.isEmpty() ? "auto" : s;
  }

  @SimpleProperty(description = "The size or shape of the picture.")
  public String Size() {
    return size;
  }

  /**
   * Another address for the provider, such as a company proxy. Leave it empty to call
   * OpenAI or Google directly.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.ADVANCED)
  public void ServiceURL(String url) {
    this.serviceUrl = url == null ? "" : url.trim();
  }

  @SimpleProperty(category = PropertyCategory.ADVANCED)
  public String ServiceURL() {
    return serviceUrl;
  }

  /**
   * When true, the painted (not transparent) parts of the mask are the parts that change
   * in EditImageWithMask. When false, the transparent parts change.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void InvertMask(boolean invert) {
    this.invert = invert;
  }

  @SimpleProperty
  public boolean InvertMask() {
    return invert;
  }

  /** True while a picture is being made. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True while a picture is being made.")
  public boolean Busy() {
    return busy;
  }

  /** Any text the model sent with the last picture, such as the prompt it really used. */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Any text the model sent with the last picture.")
  public String ResponseText() {
    return lastText;
  }

  // endregion

  // region Methods

  /** Makes a picture from a description. */
  @SimpleFunction(description = "Makes a picture from a description.")
  public void CreateImage(final String description) {
    run(description, null, null, false);
  }

  /**
   * Changes a picture following a description. The source can be a Canvas, an Image, or
   * the path of a picture file.
   */
  @SimpleFunction(description = "Changes a picture following a description. The source can be "
      + "a Canvas, an Image or the path of a picture file.")
  public void EditImage(Object source, final String description) {
    Bitmap bitmap = loadImage(source);
    if (bitmap == null) {
      ErrorOccurred(-1, "EditImage could not read the source picture.");
      return;
    }
    run(description, png(bitmap), null, true);
  }

  /**
   * Changes only part of a picture. The mask marks the part to change (see InvertMask).
   * Gemini models do not take a mask, so they change the picture as a whole.
   */
  @SimpleFunction(description = "Changes only the part of the picture marked by the mask. "
      + "Gemini models ignore the mask.")
  public void EditImageWithMask(Object imageSource, Object maskSource, final String prompt) {
    Bitmap bitmap = loadImage(imageSource);
    Bitmap mask = loadImage(maskSource);
    if (bitmap == null || mask == null) {
      ErrorOccurred(-1, "EditImageWithMask could not read the picture or the mask.");
      return;
    }
    run(prompt, png(bitmap), png(prepareMask(mask, bitmap.getWidth(), bitmap.getHeight())),
        true);
  }

  /** The picture models you can choose from. */
  @SimpleFunction(description = "The picture models you can choose from.")
  public YailList ImageModels() {
    return YailList.makeList(Arrays.asList((Object[]) AiService.allImageModels()));
  }

  // endregion

  // region Events

  /** Runs when a new picture is ready. */
  @SimpleEvent(description = "Runs when a new picture is ready.")
  public void ImageCreated(String fileName) {
    EventDispatcher.dispatchEvent(this, "ImageCreated", fileName);
  }

  /** Runs when an edited picture is ready. */
  @SimpleEvent(description = "Runs when an edited picture is ready.")
  public void ImageEdited(String fileName) {
    EventDispatcher.dispatchEvent(this, "ImageEdited", fileName);
  }

  /** Runs when something goes wrong, such as a missing key or a refused request. */
  @SimpleEvent
  public void ErrorOccurred(int responseCode, String responseText) {
    if (!EventDispatcher.dispatchEvent(this, "ErrorOccurred", responseCode, responseText)) {
      form.dispatchErrorOccurredEvent(ImageBot.this, "ErrorOccurred",
          ErrorMessages.ERROR_IMAGEBOT_ERROR, responseCode, responseText);
    }
  }

  // endregion

  private void run(final String prompt, final AiService.Picture source,
      final AiService.Picture mask, final boolean edit) {
    final String m = model;
    final String key = apiKey;
    final String s = size;
    final String url = serviceUrl;
    busy = true;
    AsynchUtil.runAsynchronously(new Runnable() {
      @Override
      public void run() {
        try {
          AiService.Picture pic = AiService.createImage(AiService.imageProvider(m), m, key,
              prompt, s, source, mask, url);
          final String path = save(pic);
          final String text = pic.text == null ? "" : pic.text;
          form.runOnUiThread(new Runnable() {
            @Override
            public void run() {
              busy = false;
              lastText = text;
              if (edit) {
                ImageEdited(path);
              } else {
                ImageCreated(path);
              }
            }
          });
        } catch (final AiService.AiException e) {
          fail(e.code, e.getMessage());
        } catch (final IOException e) {
          fail(0, "Could not save the picture: " + e.getMessage());
        }
      }
    });
  }

  private void fail(final int code, final String message) {
    Log.e(LOG_TAG, message);
    form.runOnUiThread(new Runnable() {
      @Override
      public void run() {
        busy = false;
        ErrorOccurred(code, message);
      }
    });
  }

  private String save(AiService.Picture pic) throws IOException {
    String ext = pic.mime != null && pic.mime.contains("jpeg") ? ".jpg"
        : pic.mime != null && pic.mime.contains("webp") ? ".webp" : ".png";
    File outFile = FileUtil.getOutputFile("ImageBot");
    String path = outFile.getAbsolutePath();
    if (!path.endsWith(ext)) {
      outFile = new File(path.replaceAll("\\.[A-Za-z]+$", "") + ext);
    }
    FileOutputStream out = new FileOutputStream(outFile);
    try {
      out.write(pic.data);
      out.flush();
    } finally {
      out.close();
    }
    return outFile.getAbsolutePath();
  }

  private static AiService.Picture png(Bitmap bitmap) {
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, buffer);
    return new AiService.Picture(buffer.toByteArray(), "image/png", "");
  }

  private Bitmap loadImage(Object source) {
    try {
      if (source instanceof Canvas) {
        return ((Canvas) source).getBitmap();
      } else if (source instanceof Image) {
        Drawable d = ((Image) source).getView().getBackground();
        if (d instanceof BitmapDrawable) {
          return ((BitmapDrawable) d).getBitmap();
        }
        String picture = ((Image) source).Picture();
        return picture == null || picture.isEmpty() ? null
            : MediaUtil.getBitmapDrawable(form, picture).getBitmap();
      } else if (source != null) {
        BitmapDrawable d = MediaUtil.getBitmapDrawable(form, source.toString());
        return d == null ? null : d.getBitmap();
      }
    } catch (IOException e) {
      Log.e(LOG_TAG, "Unable to read picture", e);
    }
    return null;
  }

  private Bitmap prepareMask(Bitmap mask, int width, int height) {
    Bitmap scaled = mask.getWidth() == width && mask.getHeight() == height ? mask
        : Bitmap.createScaledBitmap(mask, width, height, false);
    Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
    android.graphics.Canvas canvas = new android.graphics.Canvas(out);
    Paint paint = new Paint();
    if (invert) {
      // OpenAI repaints the transparent parts, so turn painted parts transparent.
      paint.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[] {
          0, 0, 0, 0, 0,
          0, 0, 0, 0, 0,
          0, 0, 0, 0, 0,
          0, 0, 0, -1, 255
      })));
    }
    canvas.drawBitmap(scaled, 0.0f, 0.0f, paint);
    return out;
  }
}
