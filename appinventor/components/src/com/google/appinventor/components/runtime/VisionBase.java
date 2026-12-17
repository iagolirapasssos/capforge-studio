// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.runtime.util.MediaUtil;
import com.google.appinventor.components.runtime.util.YailDictionary;
import com.google.appinventor.components.runtime.util.YailList;
import com.google.appinventor.components.runtime.vision.VisionSdk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the Computer Vision components share: reads the picture off the main thread, hands it
 * to Google ML Kit (on the phone, no server) and reports failures through ErrorOccurred.
 */
@SimpleObject
public abstract class VisionBase extends AndroidNonvisibleComponent {
  private static final int MAX_SIDE = 2048;

  /** Runs one ML Kit request on a picture. */
  protected interface Job {
    void run(VisionSdk sdk, Bitmap bitmap, VisionSdk.Result result);
  }

  protected final String logTag;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final VisionSdk sdk;
  private final String missing;

  protected VisionBase(ComponentContainer container, String logTag) {
    super(container.$form());
    this.logTag = logTag;
    VisionSdk s = null;
    String why = null;
    try {
      s = new VisionSdk();
    } catch (Throwable e) {
      // ML Kit is not in the app (the Companion) or failed to start.
      why = String.valueOf(e);
      Log.w(logTag, "Google ML Kit is not available", e);
    }
    sdk = s;
    missing = why;
  }

  /**
   * Reads the picture at path (an asset, a file, or what Camera or ImagePicker returned) and
   * runs the job on it. onResult runs on the main thread.
   */
  protected void analyze(final String path, final Job job, final VisionSdk.Result onResult) {
    if (sdk == null) {
      ErrorOccurred("Computer Vision works in the built app (APK or AAB), not in the Companion"
          + (missing == null ? "" : " (" + missing + ")"));
      return;
    }
    if (path == null || path.length() == 0) {
      ErrorOccurred("Choose a picture first");
      return;
    }
    final VisionSdk.Result result = new VisionSdk.Result() {
      @Override
      public void onResult(final List<Map<String, Object>> items, final String text) {
        handler.post(new Runnable() {
          @Override
          public void run() {
            onResult.onResult(items, text);
          }
        });
      }

      @Override
      public void onError(final String message) {
        handler.post(new Runnable() {
          @Override
          public void run() {
            ErrorOccurred(message);
          }
        });
      }
    };
    new Thread(new Runnable() {
      @Override
      public void run() {
        try {
          Bitmap bitmap = load(path);
          job.run(sdk, bitmap, result);
        } catch (Throwable e) {
          Log.e(logTag, "Could not analyze " + path, e);
          result.onError("Could not read the picture " + path + ": " + e.getMessage());
        }
      }
    }).start();
  }

  private Bitmap load(String path) throws Exception {
    BitmapDrawable drawable = MediaUtil.getBitmapDrawable(form, path);
    if (drawable == null || drawable.getBitmap() == null) {
      throw new IllegalArgumentException("not a picture");
    }
    Bitmap bitmap = drawable.getBitmap();
    int w = bitmap.getWidth();
    int h = bitmap.getHeight();
    int side = Math.max(w, h);
    if (side > MAX_SIDE) {
      float scale = MAX_SIDE / (float) side;
      bitmap = Bitmap.createScaledBitmap(bitmap, Math.round(w * scale), Math.round(h * scale),
          true);
    }
    if (bitmap.getConfig() != Bitmap.Config.ARGB_8888) {
      bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false);
    }
    return bitmap;
  }

  /** The items as a list of dictionaries, ready for the blocks. */
  protected static YailList dictionaries(List<Map<String, Object>> items) {
    List<YailDictionary> out = new ArrayList<>();
    for (Map<String, Object> item : items) {
      out.add(YailDictionary.makeDictionary(new LinkedHashMap<Object, Object>(item)));
    }
    return YailList.makeList(out);
  }

  /** One field of every item, as a list. */
  protected static YailList column(List<Map<String, Object>> items, String key) {
    List<Object> out = new ArrayList<>();
    for (Map<String, Object> item : items) {
      out.add(item.get(key));
    }
    return YailList.makeList(out);
  }

  /**
   * Runs when a picture could not be read or analyzed, and in the Companion, where Computer
   * Vision does not work because Google ML Kit comes only with the built app.
   *
   * @param message what went wrong
   */
  @SimpleEvent(description = "Runs when a picture could not be read or analyzed. In the "
      + "Companion, Computer Vision does not work: test it in the built app.")
  public void ErrorOccurred(String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", message);
  }
}
