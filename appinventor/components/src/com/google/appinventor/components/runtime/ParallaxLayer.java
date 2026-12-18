// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the CapForge Studio contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.Log;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.MediaUtil;

/**
 * A background picture of a Canvas that moves slower than the game world, for a parallax effect:
 * far mountains move little, near hills move more, and clouds can drift by themselves.
 */
@DesignerComponent(version = YaVersion.PARALLAXLAYER_COMPONENT_VERSION,
    description = "<p>A scenery layer behind the sprites and tiles of a Canvas, such as "
        + "mountains, hills, clouds or a city skyline. When the camera of the Canvas moves, the "
        + "layer moves by <code>ScrollFactor</code> times as much: 0 stays still, 0.2 looks far "
        + "away, 0.6 looks near and 1 moves with the world. Add several layers for depth: those "
        + "with a smaller ScrollFactor are drawn first. <code>DriftSpeed</code> makes a layer "
        + "move by itself, like clouds.</p>",
    category = ComponentCategory.ANIMATION,
    nonVisible = true,
    iconName = "images/parallax.svg")
@SimpleObject
public final class ParallaxLayer extends AndroidNonvisibleComponent implements OnDestroyListener {

  private static final String LOG_TAG = "ParallaxLayer";

  private Canvas canvas;
  private String picture = "";
  private double scrollFactor = 0.5;
  private double scrollFactorY = 0;
  private int top = 0;
  private int height = 0;
  private boolean repeatX = true;
  private boolean repeatY = false;
  private double driftSpeed = 0;
  private double opacity = 1;
  private boolean visible = true;
  private double driftOffset = 0;
  private long lastDrift = 0;
  private Bitmap source;
  private Bitmap scaled;
  private int scaledHeight = -1;
  private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
  private final RectF dst = new RectF();

  public ParallaxLayer(ComponentContainer container) {
    super(container.$form());
    form.registerForOnDestroy(this);
  }

  @Override
  public void onDestroy() {
    if (canvas != null) {
      canvas.removeParallaxLayer(this);
    }
  }

  // ---- properties ----

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COMPONENT
      + ":com.google.appinventor.components.runtime.Canvas")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The Canvas that shows this layer.")
  public void Canvas(Canvas canvas) {
    if (this.canvas != null) {
      this.canvas.removeParallaxLayer(this);
    }
    this.canvas = canvas;
    if (canvas != null) {
      canvas.addParallaxLayer(this);
    }
  }

  @SimpleProperty
  public Canvas Canvas() {
    return canvas;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_ASSET, defaultValue = "")
  @SimpleProperty
  public void Picture(String path) {
    picture = path == null ? "" : path;
    source = null;
    scaled = null;
    scaledHeight = -1;
    if (!picture.isEmpty()) {
      try {
        Drawable d = MediaUtil.getBitmapDrawable(form, picture);
        if (d instanceof BitmapDrawable) {
          source = ((BitmapDrawable) d).getBitmap();
        }
      } catch (Exception e) {
        Log.e(LOG_TAG, "Unable to load " + picture, e);
      }
    }
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The picture of the layer. Pictures with transparent parts, such as "
          + "mountains on a transparent sky, let the layers behind show through.")
  public String Picture() {
    return picture;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "0.5")
  @SimpleProperty
  public void ScrollFactor(double factor) {
    scrollFactor = factor;
    if (canvas != null) {
      canvas.sortParallaxLayers();
    }
    changed();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "How much the layer moves when the camera moves sideways: 0 stays still, "
          + "0.2 looks far away, 0.6 looks near and 1 moves with the world.")
  public double ScrollFactor() {
    return scrollFactor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "0")
  @SimpleProperty
  public void ScrollFactorY(double factor) {
    scrollFactorY = factor;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "How much the layer moves when the camera moves up or down.")
  public double ScrollFactorY() {
    return scrollFactorY;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_INTEGER, defaultValue = "0")
  @SimpleProperty
  public void Top(int top) {
    this.top = top;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The distance in pixels from the top of the Canvas to the top of the layer.")
  public int Top() {
    return top;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty
  public void Height(int height) {
    this.height = Math.max(0, height);
    scaled = null;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The height of the layer in pixels; the width follows the picture. 0 makes "
          + "the layer as tall as the Canvas.")
  public int Height() {
    return height;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty
  public void RepeatX(boolean repeat) {
    repeatX = repeat;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Whether the picture repeats sideways to fill the whole Canvas.")
  public boolean RepeatX() {
    return repeatX;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "False")
  @SimpleProperty
  public void RepeatY(boolean repeat) {
    repeatY = repeat;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Whether the picture repeats up and down, for tall worlds such as a tower.")
  public boolean RepeatY() {
    return repeatY;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "0")
  @SimpleProperty
  public void DriftSpeed(double speed) {
    driftSpeed = speed;
    lastDrift = 0;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Pixels per second that the layer moves by itself, like clouds. Negative "
          + "values move it to the left.")
  public double DriftSpeed() {
    return driftSpeed;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "1")
  @SimpleProperty
  public void Opacity(double opacity) {
    this.opacity = Math.max(0, Math.min(1, opacity));
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "From 0 (invisible) to 1 (solid).")
  public double Opacity() {
    return opacity;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty
  public void Visible(boolean visible) {
    this.visible = visible;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Whether the layer is drawn.")
  public boolean Visible() {
    return visible;
  }

  @SimpleFunction(description = "Puts a layer that drifts back where it started.")
  public void ResetDrift() {
    driftOffset = 0;
    lastDrift = 0;
    changed();
  }

  // ---- drawing, called by the Canvas ----

  /** Whether the layer moves by itself, so the Canvas keeps redrawing. */
  boolean isAnimating() {
    return visible && driftSpeed != 0 && source != null;
  }

  void drawOn(android.graphics.Canvas c, float density, float camX, float camY,
      int viewW, int viewH) {
    if (!visible || source == null || opacity <= 0) {
      return;
    }
    long now = SystemClock.uptimeMillis();
    if (driftSpeed != 0) {
      if (lastDrift != 0) {
        driftOffset += driftSpeed * (now - lastDrift) / 1000.0;
      }
      lastDrift = now;
    }
    int hDp = height > 0 ? height : viewH;
    int hPx = Math.max(1, Math.round(hDp * density));
    if (scaled == null || scaledHeight != hPx) {
      int wPx = Math.max(1, Math.round(source.getWidth() * (float) hPx / source.getHeight()));
      try {
        scaled = Bitmap.createScaledBitmap(source, wPx, hPx, true);
      } catch (OutOfMemoryError e) {
        scaled = source;
      }
      scaledHeight = hPx;
    }
    float w = scaled.getWidth();
    float h = scaled.getHeight();
    float viewWPx = viewW * density;
    float viewHPx = viewH * density;
    float x = (float) ((-camX * scrollFactor + driftOffset) * density);
    float y = (float) ((top - camY * scrollFactorY) * density);
    paint.setAlpha((int) Math.round(opacity * 255));
    float x0 = x;
    if (repeatX) {
      x0 = x % w;
      if (x0 > 0) {
        x0 -= w;
      }
    }
    float y0 = y;
    if (repeatY) {
      y0 = y % h;
      if (y0 > 0) {
        y0 -= h;
      }
    }
    for (float yy = y0; yy < viewHPx; yy += h) {
      for (float xx = x0; xx < viewWPx; xx += w) {
        dst.set(xx, yy, xx + w, yy + h);
        c.drawBitmap(scaled, null, dst, paint);
        if (!repeatX) {
          break;
        }
      }
      if (!repeatY) {
        break;
      }
    }
  }

  private void changed() {
    if (canvas != null) {
      canvas.invalidateView();
    }
  }
}
