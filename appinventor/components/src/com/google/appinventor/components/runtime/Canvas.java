// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2021 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import static android.Manifest.permission.WRITE_EXTERNAL_STORAGE;

import android.app.Activity;

import android.content.Context;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;

import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;

import android.text.TextUtils;

import android.util.Base64;
import android.util.Log;

import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.RequiresApi;

import com.google.appinventor.components.annotations.Asset;
import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.IsColor;
import com.google.appinventor.components.annotations.Options;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesPermissions;

import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.ComponentConstants;
import com.google.appinventor.components.common.FileScope;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.TextAlignment;
import com.google.appinventor.components.common.YaVersion;

import com.google.appinventor.components.runtime.collect.Sets;

import com.google.appinventor.components.runtime.errors.PermissionException;
import com.google.appinventor.components.runtime.errors.StopBlocksExecution;

import com.google.appinventor.components.runtime.util.BoundingBox;
import com.google.appinventor.components.runtime.util.ErrorMessages;
import com.google.appinventor.components.runtime.util.FileUtil;
import com.google.appinventor.components.runtime.util.FileWriteOperation;
import com.google.appinventor.components.runtime.util.MediaUtil;
import com.google.appinventor.components.runtime.util.PaintUtil;
import com.google.appinventor.components.runtime.util.ScopedFile;
import com.google.appinventor.components.runtime.util.SdkLevel;
import com.google.appinventor.components.runtime.util.Synchronizer;
import com.google.appinventor.components.runtime.util.YailList;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/**
 * A two-dimensional touch-sensitive rectangular panel on which drawing can
 * be done and sprites can be moved.
 *
 * The {@link #BackgroundColor()}, {@link #PaintColor()}, {@link #BackgroundImage()},
 * {@link #Width()}, and {@link #Height()} of the `Canvas` can be set in either the Designer or in
 * the Blocks Editor. The `Width` and `Height` are measured in pixels and must be positive.
 *
 * Any location on the `Canvas` can be specified as a pair of `(X, Y)` values, where
 *
 * * X is the number of pixels away from the left edge of the `Canvas`
 * * Y is the number of pixels away from the top edge of the `Canvas`
 *
 * There are events to tell when and where a `Canvas` has been touched or a Sprite
 * ({@link ImageSprite} or {@link Ball}) has been dragged. There are also methods for drawing
 * points, lines, circles, shapes, arcs, and text.
 *
 * @internaldoc
 *
 * Conceptually, a sprite consists of the following layers, from back
 * to front (with items in front being drawn on top):
 *
 * * background color
 * * background image
 * * the "drawing layer", populated through calls to
 *      {@link #DrawPoint(int,int)}, {@link #DrawCircle(int,int,float,boolean)},
 *      {@link #DrawText(String,int,int)}, and
 *      {@link #DrawTextAtAngle(String,int,int,float)}, and
 *      {@link #SetBackgroundPixelColor(int,int,int)}
 * * the sprite layer, where sprites with higher Z values are drawn
 *      in front of (after) sprites with lower Z values.
 *
 * To the user, the first three layers are all the background, in terms
 * of the behavior of {@link #SetBackgroundPixelColor(int,int,int)} and
 * {@link #GetBackgroundPixelColor(int,int)}.  For historical reasons,
 * changing the background color or image clears the drawing layer.
 */
@DesignerComponent(version = YaVersion.CANVAS_COMPONENT_VERSION,
    description = "<p>A two-dimensional touch-sensitive rectangular panel on " +
    "which drawing can be done and sprites can be moved.</p> " +
    "<p>The <code>BackgroundColor</code>, <code>PaintColor</code>, " +
    "<code>BackgroundImage</code>, <code>Width</code>, and " +
    "<code>Height</code> of the Canvas can be set in either the Designer or " +
    "in the Blocks Editor.  The <code>Width</code> and <code>Height</code> " +
    "are measured in pixels and must be positive.</p>" +
    "<p>Any location on the Canvas can be specified as a pair of " +
    "(X, Y) values, where <ul> " +
    "<li>X is the number of pixels away from the left edge of the Canvas</li>" +
    "<li>Y is the number of pixels away from the top edge of the Canvas</li>" +
    "</ul>.</p> " +
    "<p>There are events to tell when and where a Canvas has been touched or " +
    "a <code>Sprite</code> (<code>ImageSprite</code> or <code>Ball</code>) " +
    "has been dragged.  There are also methods for drawing points, lines, " +
    "and circles.</p>",
    category = ComponentCategory.ANIMATION,
    iconName = "images/canvas.png")
@SimpleObject
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public final class Canvas extends AndroidViewComponent implements ComponentContainer {
  private static final String LOG_TAG = "Canvas";

  private final Activity context;
  private final CanvasView view;

  // Android can't correctly give the width and height of a canvas until
  // something has been drawn on it.
  private boolean drawn;

  // Variables behind properties
  private int paintColor;
  private final Paint paint;
  private int backgroundColor;
  private String backgroundImagePath = "";
  private int textAlignment;
  private boolean extendMovesOutsideCanvas = false;

  // A game world that can be bigger than the canvas, seen through a camera.
  private int worldWidth = 0;   // 0 = same as the canvas
  private int worldHeight = 0;  // 0 = same as the canvas
  private float cameraX = 0;
  private float cameraY = 0;
  private Sprite followedSprite = null;
  private final List<TileMap> tileMaps = new ArrayList<TileMap>();
  private final List<ParallaxLayer> parallaxLayers = new ArrayList<ParallaxLayer>();
  
  /**
   * The number of pixels right, left, up, or down, a sequence of drags must
   * move from the starting point to be considered a drag (instead of a
   * touch).
   */
  // This used to be 15 and people complained that they could not draw small circles. So we
  // made it a user settable property because if the threshold is too small, then touches might
  // be misinterpreted as drags. Default value is appropriate for most cases but there may be
  // different requirements. This might require more experimentation. We might also want to take
  // screen resolution into account and/or try to make a more clever motion parser.
  private int tapThreshold = 15;

  // Default values
  private static final int MIN_WIDTH_HEIGHT = 1;
  private static final float DEFAULT_LINE_WIDTH = 2;
  private static final int DEFAULT_PAINT_COLOR = Component.COLOR_BLACK;
  private static final int DEFAULT_BACKGROUND_COLOR = Component.COLOR_WHITE;
  private static final int DEFAULT_TEXTALIGNMENT = Component.ALIGNMENT_CENTER;
  private static final int FLING_INTERVAL = 1000;  // ms
  private static final int DEFAULT_TAP_THRESHOLD = 15;

  // Keep track of enclosed sprites.  This list should always be
  // sorted by increasing sprite.Z().
  private final List<Sprite> sprites;

  // Handle touches and drags
  private final MotionEventParser motionEventParser;

  // Handle fling events
  private final GestureDetector mGestureDetector;

  // The canvas has built-in detectors that trigger on touch, drag, touchDown,
  // TouchUp and Fling gestures.  It also maintains a set of additional gesture detectors
  // that can respond to motion events. These detectors
  // will typically be implemented by extension components that add the detector to this set.

  private final Set<ExtensionGestureDetector> extensionGestureDetectors = Sets.newHashSet();

  private Form form = $form();

  // Do we have storage permission?
  private boolean havePermission = false;

  // additional gesture detectors must implement this interface
  public interface ExtensionGestureDetector {
    boolean onTouchEvent(MotionEvent event);
  };

  /**
   * Parser for Android {@link android.view.MotionEvent} sequences, which calls
   * the appropriate event handlers.  Specifically:
   * <ul>
   * <li> If a {@link android.view.MotionEvent#ACTION_DOWN} is followed by one
   * or more {@link android.view.MotionEvent#ACTION_MOVE} events, a sequence of
   * {@link Sprite#Dragged(float, float, float, float, float, float)}
   * calls are generated for sprites that were touched, and the final
   * {@link android.view.MotionEvent#ACTION_UP} is ignored.
   *
   * <li> If a {@link android.view.MotionEvent#ACTION_DOWN} is followed by an
   * {@link android.view.MotionEvent#ACTION_UP} event either immediately or
   * after {@link android.view.MotionEvent#ACTION_MOVE} events that take it no
   * further than {@link #tapThreshold} pixels horizontally or vertically from
   * the start point, it is interpreted as a touch, and a single call to
   * {@link Sprite#Touched(float, float)} for each touched sprite is
   * generated.
   * </ul>
   *
   * After the {@code Dragged()} or {@code Touched()} methods are called for
   * any applicable sprites, a call is made to
   * {@link Canvas#Dragged(float, float, float, float, float, float, boolean)}
   * or {@link Canvas#Touched(float, float, boolean)}, respectively.  The
   * additional final argument indicates whether it was preceded by one or
   * more calls to a sprite, i.e., whether the locations on the canvas had a
   * sprite on them ({@code true}) or were empty of sprites {@code false}).
   *
   *
   */
  class MotionEventParser {
    /**
     * The width of a finger.  This is used in determining whether a sprite is
     * touched.  Specifically, this is used to determine the horizontal extent
     * of a bounding box that is tested for collision with each sprite.  The
     * vertical extent is determined by {@link #FINGER_HEIGHT}.
     */
    public static final int FINGER_WIDTH = 24;

    /**
     * The height of a finger.  This is used in determining whether a sprite is
     * touched.  Specifically, this is used to determine the vertical extent
     * of a bounding box that is tested for collision with each sprite.  The
     * horizontal extent is determined by {@link #FINGER_WIDTH}.
     */
    public static final int FINGER_HEIGHT = 24;

    private static final int HALF_FINGER_WIDTH = FINGER_WIDTH / 2;
    private static final int HALF_FINGER_HEIGHT = FINGER_HEIGHT / 2;

    /**
     * The set of sprites encountered in a touch or drag sequence.  Checks are
     * only made for sprites at the endpoints of each drag.
     */
    private final List<Sprite> draggedSprites = new ArrayList<Sprite>();

    // startX and startY hold the coordinates of where a touch/drag started
    private static final int UNSET = -1;
    private float startX = UNSET;
    private float startY = UNSET;

    // lastX and lastY hold the coordinates of the previous step of a drag
    private float lastX = UNSET;
    private float lastY = UNSET;

    // Is this sequence of events a drag? I.e., has the touch point moved away
    // from the start point?
    private boolean isDrag = false;

    private boolean drag = false;

    void parse(MotionEvent event) {
      int width = Width();
      int height = Height();

      // Coordinates less than 0 can be returned if a move begins within a
      // view and ends outside of it.  Because negative coordinates would
      // probably confuse the user (as they did me) and would not be useful,
      // we replace any negative values with zero.
      float sx = Math.max(0, (int) event.getX() / $form().deviceDensity());
      float sy = Math.max(0, (int) event.getY() / $form().deviceDensity());
      // Touches are reported in world coordinates (the camera's position is added).
      float x = sx + cameraX;
      float y = sy + cameraY;
      int ww = worldWidth();
      int wh = worldHeight();

      // Also make sure that by adding or subtracting a half finger that
      // we don't go out of bounds.
      BoundingBox rect = new BoundingBox(
          Math.max(0, (int) x - HALF_FINGER_HEIGHT),
          Math.max(0, (int) y - HALF_FINGER_WIDTH),
          Math.min(ww - 1, (int) x + HALF_FINGER_WIDTH),
          Math.min(wh - 1, (int) y + HALF_FINGER_HEIGHT));

      switch (event.getAction()) {
        case MotionEvent.ACTION_DOWN:
          draggedSprites.clear();
          startX = x;
          startY = y;
          lastX = x;
          lastY = y;
          drag = false;
          isDrag = false;
          for (Sprite sprite : sprites) {
            if (sprite.Enabled() && sprite.Visible() && sprite.intersectsWith(rect)) {
              draggedSprites.add(sprite);
              sprite.TouchDown(startX, startY);
            }
          }
          TouchDown(startX, startY);
          break;

        case MotionEvent.ACTION_MOVE:
          // Ensure that this was preceded by an ACTION_DOWN
          if (startX == UNSET || startY == UNSET || lastX == UNSET || lastY == UNSET) {
            Log.w(LOG_TAG, "In Canvas.MotionEventParser.parse(), " +
                "an ACTION_MOVE was passed without a preceding ACTION_DOWN: " + event);
          }

          // If the new point is near the start point, it may just be a tap
          if (!isDrag &&
              (Math.abs(x - startX) < tapThreshold && Math.abs(y - startY) < tapThreshold)) {
            break;
          }
          // Otherwise, it's a drag.
          isDrag = true;
          drag = true;

          // Don't let MOVE extend beyond the bounds of the canvas
          // if ExtendMovesOutsideCanvas is false
          if (((sx <= 0) || (sx > width) || (sy <= 0) || (sy > height))
              && (! extendMovesOutsideCanvas)) {
            break;
          }

          // Update draggedSprites by adding any that are currently being
          // touched.
          for (Sprite sprite : sprites) {
            if (!draggedSprites.contains(sprite)
                && sprite.Enabled() && sprite.Visible()
                && sprite.intersectsWith(rect)) {
              draggedSprites.add(sprite);
            }
          }

          // Raise a Dragged event for any affected sprites
          boolean handled = false;
          for (Sprite sprite : draggedSprites) {
            if (sprite.Enabled() && sprite.Visible()) {
              sprite.Dragged(startX, startY, lastX, lastY, x, y);
              handled = true;
            }
          }

          // Last argument indicates whether a sprite handled the drag
          Dragged(startX, startY, lastX, lastY, x, y, handled);
          lastX = x;
          lastY = y;
          break;

        case MotionEvent.ACTION_UP:
          // If we never strayed far from the start point, it's a tap.  (If we
          // did stray far, we've already handled the movements in the ACTION_MOVE
          // case.)
          if (!drag) {
            // It's a tap
            handled = false;
            for (Sprite sprite : draggedSprites) {
              if (sprite.Enabled() && sprite.Visible()) {
                sprite.Touched(x, y);
                sprite.TouchUp(x, y);
                handled = true;
              }
            }
            // Last argument indicates that one or more sprites handled the tap
            Touched(x, y, handled);
          }
          else {
            for (Sprite sprite : draggedSprites) {
              if (sprite.Enabled() && sprite.Visible()) {
                sprite.Touched(x, y);
                sprite.TouchUp(x, y);
              }
            }
          }
          // This is intentionally outside the if (!drag) block.
          // Even the release of a drag on the canvas should fire
          // a touch-up event.
          TouchUp(x, y);

          // Prepare for next drag
          drag = false;
          startX = UNSET;
          startY = UNSET;
          lastX = UNSET;
          lastY = UNSET;
          break;
      }
    }
  }

  /**
   * Panel for drawing and manipulating sprites.
   *
   */
  private final class CanvasView extends View {
    // Variables to implement View
    private android.graphics.Canvas canvas;
    private Bitmap bitmap;  // Bitmap backing Canvas

    // Support for background images
    private BitmapDrawable backgroundDrawable;

    // Support for GetBackgroundPixelColor() and GetPixelColor().

    // scaledBackgroundBitmap is a scaled version of backgroundDrawable that
    // is created only if getBackgroundPixelColor() is called.  It is set back
    // to null whenever the canvas size or backgroundDrawable changes.
    private Bitmap scaledBackgroundBitmap;

    // completeBitmap is created if the user calls getPixelColor().  It is set
    // back to null whenever the view is redrawn.  If available, it is used
    // when the Canvas is saved to a file.
    private Bitmap completeBitmap;

    // Drawing layers. layers.get(0) is the bottom layer. The fields bitmap and canvas
    // always point at the active layer, so every drawing method draws there.
    private final List<DrawLayer> layers = new ArrayList<DrawLayer>();
    private DrawLayer activeLayer;

    public CanvasView(Context context) {
      super(context);
      bitmap = Bitmap.createBitmap(ComponentConstants.CANVAS_PREFERRED_WIDTH,
                                   ComponentConstants.CANVAS_PREFERRED_HEIGHT,
                                   Bitmap.Config.ARGB_8888);
      canvas = new android.graphics.Canvas(bitmap);
      activeLayer = new DrawLayer(BASE_LAYER, bitmap, canvas);
      layers.add(activeLayer);
    }

    private void activate(DrawLayer layer) {
      activeLayer = layer;
      bitmap = layer.bitmap;
      canvas = layer.canvas;
    }

    private void drawLayers(android.graphics.Canvas target) {
      Paint layerPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
      for (DrawLayer layer : layers) {
        if (!layer.visible || layer.alpha == 0) {
          continue;
        }
        layerPaint.setAlpha(layer.alpha);
        target.drawBitmap(layer.bitmap, 0, 0, layer.alpha == 255 ? null : layerPaint);
      }
    }

    // The background and every visible layer, without sprites.
    private Bitmap compositeWithoutSprites() {
      int w = bitmap.getWidth();
      int h = bitmap.getHeight();
      Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
      android.graphics.Canvas c = new android.graphics.Canvas(out);
      Drawable bg = getBackground();
      if (bg != null) {
        Rect old = bg.copyBounds();
        bg.setBounds(0, 0, w, h);
        bg.draw(c);
        bg.setBounds(old);
      }
      drawLayers(c);
      return out;
    }

    private DrawLayer newLayer(String name) {
      Bitmap b = Bitmap.createBitmap(Math.max(1, bitmap.getWidth()), Math.max(1, bitmap.getHeight()),
          Bitmap.Config.ARGB_8888);
      return new DrawLayer(name, b, new android.graphics.Canvas(b));
    }

    /*
     * Create a bitmap showing the background (image or color) and drawing
     * (points, lines, circles, text) layer of the view but not any sprites.
     */
    private Bitmap createBitmap() {
      int width = getWidth();
      int height = getHeight();
      Bitmap currentBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
      android.graphics.Canvas c = new android.graphics.Canvas(currentBitmap);
      layout(0, 0, width, height);
      draw(c);
      return currentBitmap;
    }

    @Override
    public void onDraw(android.graphics.Canvas canvas0) {
      completeBitmap = null;

      // This will draw the background image and color, if present.
      super.onDraw(canvas0);

      updateCameraFollow();
      float density = $form().deviceDensity();

      // Parallax backgrounds, far layers (small ScrollFactor) first.
      boolean animating = false;
      for (ParallaxLayer layer : parallaxLayers) {
        layer.drawOn(canvas0, density, cameraX, cameraY, Width(), Height());
        animating |= layer.isAnimating();
      }

      // Redraw anything that had been directly drawn on the old Canvas,
      // such as lines and circles but not Sprites.
      drawLayers(canvas0);

      boolean moved = cameraX != 0 || cameraY != 0;
      if (moved) {
        canvas0.save();
        canvas0.translate(-cameraX * density, -cameraY * density);
      }
      for (TileMap map : tileMaps) {
        map.drawOn(canvas0, density, cameraX, cameraY, Width(), Height());
      }
      // sprites is sorted by Z level, so sprites with low Z values will be
      // drawn first, potentially being hidden by Sprites with higher Z values.
      for (Sprite sprite : sprites) {
        sprite.onDraw(canvas0);
      }
      if (moved) {
        canvas0.restore();
      }
      drawn = true;
      if (animating) {
        postInvalidateOnAnimation();
      }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
      DrawLayer active = activeLayer;
      for (DrawLayer layer : layers) {
        bitmap = layer.bitmap;
        canvas = layer.canvas;
        scaleActiveBitmap(w, h);
        layer.bitmap = bitmap;
        layer.canvas = canvas;
      }
      activate(active);
    }

    private void scaleActiveBitmap(int w, int h) {
      int oldBitmapWidth = bitmap.getWidth();
      int oldBitmapHeight = bitmap.getHeight();
      if (w != oldBitmapWidth || h != oldBitmapHeight) {
        Bitmap oldBitmap = bitmap;

        // Create a new bitmap by scaling the old bitmap that contained the
        // drawing layer (points, lines, text, etc.).

        // The documentation for Bitmap.createScaledBitmap doesn't specify whether it creates a
        // mutable or immutable bitmap. Looking at the source code shows that it calls
        // Bitmap.createBitmap(Bitmap, int, int, int, int, Matrix, boolean), which is documented as
        // returning an immutable bitmap. However, it actually returns a mutable bitmap.
        // It's possible that the behavior could change in the future if they "fix" that bug.
        // Try Bitmap.createScaledBitmap, but if it gives us an immutable bitmap, we'll have to
        // create a mutable bitmap and scale the old bitmap using Canvas.drawBitmap.
        try {
          // See comment at the catch below
          Bitmap scaledBitmap = Bitmap.createScaledBitmap(oldBitmap, w, h, false);

          if (scaledBitmap.isMutable()) {
            // scaledBitmap is mutable; we can use it in a canvas.
            bitmap = scaledBitmap;
            // NOTE(lizlooney) - I tried just doing canvas.setBitmap(bitmap), but after that the
            // canvas.drawCircle() method did not work correctly. So, we need to create a whole new
            // canvas.
            canvas = new android.graphics.Canvas(bitmap);

          } else {
            // scaledBitmap is immutable; we can't use it in a canvas.

            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            // NOTE(lizlooney) - I tried just doing canvas.setBitmap(bitmap), but after that the
            // canvas.drawCircle() method did not work correctly. So, we need to create a whole new
            // canvas.
            canvas = new android.graphics.Canvas(bitmap);

            // Draw the old bitmap into the new canvas, scaling as necessary.
            Rect src = new Rect(0, 0, oldBitmapWidth, oldBitmapHeight);
            RectF dst = new RectF(0, 0, w, h);
            canvas.drawBitmap(oldBitmap, src, dst, null);
          }

        } catch (IllegalArgumentException ioe) {
          // There's some kind of order of events issue that results in w or h being zero.
          // I'm guessing that this is a result of specifying width or height as FILL_PARRENT on an
          // opening screen.   In any case, w<=0 or h<=0 causes the call to createScaledBitmap
          // to throw an illegal argument.  If this happens we simply don't draw the bitmap
          // (which would be of width or height 0)
          // TODO(hal): Investigate this further to see what is causes the w=0 or h=0 and see if
          // there is a more high-level fix.

          Log.e(LOG_TAG, "Bad values to createScaledBimap w = " + w + ", h = " + h);
        }

        // The following has nothing to do with the scaling in this method.
        // It has to do with scaling the background image for GetColor().
        // Specifically, it says we need to regenerate the bitmap representing
        // the background color/image if a call to GetColor() is made.
        scaledBackgroundBitmap = null;
      }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int preferredWidth;
      int preferredHeight;
      if (backgroundDrawable != null) {
        // Drawable.getIntrinsicWidth/Height gives weird values, but Bitmap.getWidth/Height works.
        Bitmap bitmap = backgroundDrawable.getBitmap();
        preferredWidth = bitmap.getWidth();
        preferredHeight = bitmap.getHeight();
      } else {
        preferredWidth = ComponentConstants.CANVAS_PREFERRED_WIDTH;
        preferredHeight = ComponentConstants.CANVAS_PREFERRED_HEIGHT;
      }
      setMeasuredDimension(getSize(widthMeasureSpec, preferredWidth),
          getSize(heightMeasureSpec, preferredHeight));
    }

    private int getSize(int measureSpec, int preferredSize) {
      int result;
      int specMode = MeasureSpec.getMode(measureSpec);
      int specSize = MeasureSpec.getSize(measureSpec);

      if (specMode == MeasureSpec.EXACTLY) {
        // We were told how big to be
        result = specSize;
      } else {
        // Use the preferred size.
        result = preferredSize;
        if (specMode == MeasureSpec.AT_MOST) {
          // Respect AT_MOST value if that was what is called for by measureSpec
          result = Math.min(result, specSize);
        }
      }

      return result;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
      // The following call results in the Form not grabbing our events and
      // handling dragging on its own, which it wants to do to handle scrolling.
      // Its effect only lasts long as the current set of motion events
      // generated during this touch and drag sequence.  Consequently, it needs
      // to be called here, so that it happens for each touch-drag sequence.
      container.$form().dontGrabTouchEventsForComponent();
      int action = event.getActionMasked();
      if (action == MotionEvent.ACTION_DOWN) {
        inStroke = true;
        strokeSnapshotTaken = false;
      }
      motionEventParser.parse(event);
      mGestureDetector.onTouchEvent(event); // handle onFling here
      // let each detector in the custom list handle the event
      for (ExtensionGestureDetector g : extensionGestureDetectors) {
        //  Log.i("Canvas", "Calling detector: " + g.toString());
        //  Log.i("Canvas", "sending motion event " + event.toString());
        g.onTouchEvent(event);
      }
      if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
        inStroke = false;
      }
      return true;
    }

    // Methods supporting properties

    // This mutates backgroundImagePath in the outer class
    // and backgroundDrawable in this class.
    //
    // This erases the drawing layer (lines, text, etc.), whether or not
    // a valid image is loaded, to be compatible with earlier versions
    // of App Inventor.
    void setBackgroundImage(String path) {
      backgroundImagePath = (path == null) ? "" : path;
      backgroundDrawable = null;
      scaledBackgroundBitmap = null;

      if (!TextUtils.isEmpty(backgroundImagePath)) {
        try {
          backgroundDrawable = MediaUtil.getBitmapDrawable(container.$form(), backgroundImagePath);
        } catch (IOException ioe) {
          Log.e(LOG_TAG, "Unable to load " + backgroundImagePath);
        }
      }

      setBackground();

      clearDrawingLayer();  // will call invalidate()
    }

    @RequiresApi(api = android.os.Build.VERSION_CODES.FROYO)
    void setBackgroundImageBase64(String imageUrl) {
      backgroundImagePath = (imageUrl == null) ? "" : imageUrl;
      backgroundDrawable = null;
      scaledBackgroundBitmap = null;

      if (!TextUtils.isEmpty(backgroundImagePath)) {
        byte[] decodedString = Base64.decode(backgroundImagePath, Base64.DEFAULT);
        android.graphics.Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
        backgroundDrawable = new BitmapDrawable(decodedByte);
      }

      setBackground();
      clearDrawingLayer();  // will call invalidate()
    }

    private void setBackground() {
      Drawable setDraw = backgroundDrawable;
      if (!backgroundImagePath.isEmpty() && backgroundDrawable != null
          && backgroundDrawable.getConstantState() != null) {
        setDraw = backgroundDrawable.getConstantState().newDrawable();
        setDraw.setColorFilter((backgroundColor != Component.COLOR_DEFAULT) ? backgroundColor : Component.COLOR_WHITE,
            PorterDuff.Mode.DST_OVER);
      }
      else {
        setDraw = new ColorDrawable(
            (backgroundColor != Component.COLOR_DEFAULT) ? backgroundColor : Component.COLOR_WHITE);
      }
      setBackgroundDrawable(setDraw);
    }

    private void clearDrawingLayer() {
      for (DrawLayer layer : layers) {
        layer.canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
      }
      invalidate();
    }

    // The color drawn at (x, y) by the topmost visible layer, or transparent.
    private int drawnPixel(int x, int y) {
      for (int i = layers.size() - 1; i >= 0; i--) {
        DrawLayer layer = layers.get(i);
        if (!layer.visible || layer.alpha == 0) {
          continue;
        }
        int c = layer.bitmap.getPixel(x, y);
        if (c != Color.TRANSPARENT) {
          return c;
        }
      }
      return Color.TRANSPARENT;
    }

    // This mutates backgroundColor in the outer class.
    // This erases the drawing layer (lines, text, etc.) to be compatible
    // with earlier versions of App Inventor.
    @Override
    public void setBackgroundColor(int color) {
      backgroundColor = color;

      setBackground();

      clearDrawingLayer();
    }

    // These methods support SimpleFunctions.
    private void drawTextAtAngle(String text, int x, int y, float angle) {
      canvas.save();
      canvas.rotate(-angle, x, y);
      canvas.drawText(text, x, y, paint);
      canvas.restore();
      invalidate();
    }

    // This intentionally ignores sprites.
    private int getBackgroundPixelColor(int x, int y) {
      // If the request is out of bounds, return COLOR_NONE.
      if (x < 0 || x >= bitmap.getWidth() ||
          y < 0 || y >= bitmap.getHeight()) {
        return Component.COLOR_NONE;
      }

      try {
        // First check if anything has been drawn on the bitmap
        // (such as by DrawPoint, DrawCircle, etc.).
        int color = drawnPixel(x, y);
        if (color != Color.TRANSPARENT) {
          return color;
        }

        // If nothing has been drawn on the bitmap at that location,
        // check if there is a background image.
        if (backgroundDrawable != null) {
          if (scaledBackgroundBitmap == null) {
            scaledBackgroundBitmap = Bitmap.createScaledBitmap(
                backgroundDrawable.getBitmap(),
                bitmap.getWidth(), bitmap.getHeight(),
                false);  // false argument indicates not to filter
          }
          color = scaledBackgroundBitmap.getPixel(x, y);
          return color;
        }

        // If there is no background image, use the background color.
        if (Color.alpha(backgroundColor) != 0) {
          return backgroundColor;
        }
        return Component.COLOR_NONE;
      } catch (IllegalArgumentException e) {
        // This should never occur, since we have checked bounds.
        Log.e(LOG_TAG,
            String.format("Returning COLOR_NONE (exception) from getBackgroundPixelColor."));
        return Component.COLOR_NONE;
      }
    }

    private int getPixelColor(int x, int y) {
      // If the request is out of bounds, return COLOR_NONE.
      if (x < 0 || x >= bitmap.getWidth() ||
          y < 0 || y >= bitmap.getHeight()) {
        return Component.COLOR_NONE;
      }

      // If the bitmap isn't available, try to avoid rebuilding it.
      if (completeBitmap == null) {
        // If there are no visible sprites, just call getBackgroundPixelColor().
        boolean anySpritesVisible = false;
        for (Sprite sprite : sprites) {
          if (sprite.Visible()) {
            anySpritesVisible = true;
            break;
          }
        }
        if (!anySpritesVisible) {
          return getBackgroundPixelColor(x, y);
        }

        // TODO(user): If needed for efficiency, check whether there are any
        // sprites overlapping (x, y).  If not, we can just call getBackgroundPixelColor().
        // If so, maybe we can just draw those sprites instead of building a full
        // cache of the view.

        completeBitmap = createBitmap();
      }

      // Check the complete bitmap.
      try {
        return completeBitmap.getPixel(x, y);
      } catch (IllegalArgumentException e) {
        // This should never occur, since we have checked bounds.
        Log.e(LOG_TAG,
            String.format("Returning COLOR_NONE (exception) from getPixelColor."));
        return Component.COLOR_NONE;
      }
    }
  }

  // Drawing layers, undo and flood fill.
  private static final String BASE_LAYER = "base";
  private static final int UNDO_LIMIT = 10;

  private static final class DrawLayer {
    String name;
    Bitmap bitmap;
    android.graphics.Canvas canvas;
    boolean visible = true;
    int alpha = 255;

    DrawLayer(String name, Bitmap bitmap, android.graphics.Canvas canvas) {
      this.name = name;
      this.bitmap = bitmap;
      this.canvas = canvas;
    }
  }

  private static final class Snapshot {
    final DrawLayer layer;
    final Bitmap pixels;

    Snapshot(DrawLayer layer, Bitmap pixels) {
      this.layer = layer;
      this.pixels = pixels;
    }
  }

  private final LinkedList<Snapshot> undoStack = new LinkedList<Snapshot>();
  private final LinkedList<Snapshot> redoStack = new LinkedList<Snapshot>();
  private boolean inStroke = false;
  private boolean strokeSnapshotTaken = false;
  private int fillGap = 1;


  public Canvas(ComponentContainer container) {
    super(container);
    context = container.$context();

    // Create view and add it to its designated container.
    view = new CanvasView(context);
    container.$add(this);

    paint = new Paint();
    paint.setFlags(Paint.ANTI_ALIAS_FLAG);

    // Set default properties.
    LineWidth(DEFAULT_LINE_WIDTH);
    PaintColor(DEFAULT_PAINT_COLOR);
    BackgroundColor(DEFAULT_BACKGROUND_COLOR);
    TextAlignment(DEFAULT_TEXTALIGNMENT);
    FontSize(Component.FONT_DEFAULT_SIZE);
    TapThreshold(DEFAULT_TAP_THRESHOLD);

    sprites = new LinkedList<Sprite>();
    motionEventParser = new MotionEventParser();
    mGestureDetector = new GestureDetector(context, new FlingGestureListener());
    if (FileUtil.needsWritePermission(form.DefaultFileScope())) {
      havePermission = !form.isDeniedPermission(WRITE_EXTERNAL_STORAGE);
    } else {
      havePermission = true;
    }
  }

  @Override
  public View getView() {
    return view;
  }



  // ---------------------------------------------------------------------------
  // Layers, undo and flood fill

  private DrawLayer findLayer(String name) {
    for (DrawLayer layer : view.layers) {
      if (layer.name.equals(name)) {
        return layer;
      }
    }
    return null;
  }

  private static Bitmap copyOf(Bitmap b) {
    return b.copy(Bitmap.Config.ARGB_8888, true);
  }

  // Saves the active layer so that Undo can bring it back. A whole finger stroke
  // (touch down to touch up) counts as one step.
  private void beginEdit() {
    if (inStroke && strokeSnapshotTaken) {
      return;
    }
    if (inStroke) {
      strokeSnapshotTaken = true;
    }
    try {
      undoStack.addLast(new Snapshot(view.activeLayer, copyOf(view.bitmap)));
    } catch (OutOfMemoryError e) {
      undoStack.clear();
      return;
    }
    while (undoStack.size() > UNDO_LIMIT) {
      undoStack.removeFirst();
    }
    redoStack.clear();
  }

  private void restore(Snapshot snap) {
    DrawLayer layer = snap.layer;
    layer.canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
    layer.canvas.drawBitmap(snap.pixels, null,
        new RectF(0, 0, layer.bitmap.getWidth(), layer.bitmap.getHeight()), null);
    view.invalidate();
  }

  /**
   * Undoes the last drawing step on the Canvas.
   */
  @SimpleFunction(description = "Undoes the last drawing step. A whole finger stroke counts "
      + "as one step. Up to 10 steps are kept.")
  public void Undo() {
    if (undoStack.isEmpty()) {
      return;
    }
    Snapshot snap = undoStack.removeLast();
    if (view.layers.contains(snap.layer)) {
      redoStack.addLast(new Snapshot(snap.layer, copyOf(snap.layer.bitmap)));
      restore(snap);
    }
  }

  /**
   * Redoes the last step that Undo took back.
   */
  @SimpleFunction(description = "Redoes the last step that Undo took back.")
  public void Redo() {
    if (redoStack.isEmpty()) {
      return;
    }
    Snapshot snap = redoStack.removeLast();
    if (view.layers.contains(snap.layer)) {
      undoStack.addLast(new Snapshot(snap.layer, copyOf(snap.layer.bitmap)));
      restore(snap);
    }
  }

  @SimpleProperty(description = "True when there is a drawing step that Undo can take back.",
      category = PropertyCategory.BEHAVIOR)
  public boolean CanUndo() {
    return !undoStack.isEmpty();
  }

  @SimpleProperty(description = "True when there is a step that Redo can bring back.",
      category = PropertyCategory.BEHAVIOR)
  public boolean CanRedo() {
    return !redoStack.isEmpty();
  }

  /**
   * The layer that drawing methods draw on.
   */
  @SimpleProperty(description = "The name of the layer that the drawing methods draw on. "
      + "Every Canvas starts with one layer called base.",
      category = PropertyCategory.BEHAVIOR)
  public String ActiveLayer() {
    return view.activeLayer.name;
  }

  @SimpleProperty
  public void ActiveLayer(String name) {
    DrawLayer layer = findLayer(name);
    if (layer == null) {
      AddLayer(name);
      layer = findLayer(name);
    }
    if (layer != null) {
      view.activate(layer);
    }
  }

  @SimpleProperty(description = "The names of the layers, from the bottom to the top.",
      category = PropertyCategory.BEHAVIOR)
  public YailList Layers() {
    List<String> names = new ArrayList<String>();
    for (DrawLayer layer : view.layers) {
      names.add(layer.name);
    }
    return YailList.makeList(names);
  }

  /**
   * Adds a transparent layer on top of the others and makes it the active layer.
   */
  @SimpleFunction(description = "Adds a transparent layer on top of the others and makes it the "
      + "active layer, so that drawing goes there. If a layer with that name exists, it just "
      + "becomes the active layer.")
  public void AddLayer(String name) {
    if (name == null || name.trim().isEmpty()) {
      return;
    }
    DrawLayer layer = findLayer(name);
    if (layer == null) {
      layer = view.newLayer(name);
      view.layers.add(layer);
    }
    view.activate(layer);
    view.invalidate();
  }

  /**
   * Removes a layer and what is drawn on it. The base layer cannot be removed.
   */
  @SimpleFunction(description = "Removes a layer and everything drawn on it. The last layer "
      + "left cannot be removed.")
  public void RemoveLayer(String name) {
    DrawLayer layer = findLayer(name);
    if (layer == null || view.layers.size() <= 1) {
      return;
    }
    int index = view.layers.indexOf(layer);
    view.layers.remove(layer);
    dropHistory(layer);
    if (view.activeLayer == layer) {
      view.activate(view.layers.get(Math.max(0, index - 1)));
    }
    view.invalidate();
  }

  private void dropHistory(DrawLayer layer) {
    for (java.util.Iterator<Snapshot> it = undoStack.iterator(); it.hasNext();) {
      if (it.next().layer == layer) {
        it.remove();
      }
    }
    for (java.util.Iterator<Snapshot> it = redoStack.iterator(); it.hasNext();) {
      if (it.next().layer == layer) {
        it.remove();
      }
    }
  }

  @SimpleFunction(description = "Renames a layer.")
  public void RenameLayer(String name, String newName) {
    DrawLayer layer = findLayer(name);
    if (layer != null && newName != null && !newName.trim().isEmpty() && findLayer(newName) == null) {
      layer.name = newName;
    }
  }

  @SimpleFunction(description = "Erases everything drawn on one layer.")
  public void ClearLayer(String name) {
    DrawLayer layer = findLayer(name);
    if (layer == null) {
      return;
    }
    DrawLayer active = view.activeLayer;
    view.activate(layer);
    beginEdit();
    view.activate(active);
    layer.canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
    view.invalidate();
  }

  @SimpleFunction(description = "Shows or hides a layer.")
  public void SetLayerVisible(String name, boolean visible) {
    DrawLayer layer = findLayer(name);
    if (layer != null) {
      layer.visible = visible;
      view.invalidate();
    }
  }

  @SimpleFunction(description = "Sets how opaque a layer is, from 0 (invisible) to 100 (solid).")
  public void SetLayerOpacity(String name, int opacity) {
    DrawLayer layer = findLayer(name);
    if (layer != null) {
      layer.alpha = Math.max(0, Math.min(100, opacity)) * 255 / 100;
      view.invalidate();
    }
  }

  @SimpleFunction(description = "Moves a layer to a position in the stack: 1 is the bottom.")
  public void MoveLayer(String name, int position) {
    DrawLayer layer = findLayer(name);
    if (layer == null) {
      return;
    }
    view.layers.remove(layer);
    int index = Math.max(0, Math.min(view.layers.size(), position - 1));
    view.layers.add(index, layer);
    view.invalidate();
  }

  @SimpleFunction(description = "Draws a layer onto the layer below it and removes it.")
  public void MergeLayerDown(String name) {
    DrawLayer layer = findLayer(name);
    if (layer == null) {
      return;
    }
    int index = view.layers.indexOf(layer);
    if (index <= 0) {
      return;
    }
    DrawLayer below = view.layers.get(index - 1);
    if (layer.visible && layer.alpha > 0) {
      Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
      p.setAlpha(layer.alpha);
      below.canvas.drawBitmap(layer.bitmap, 0, 0, p);
    }
    RemoveLayer(name);
  }

  /**
   * Extra pixels the flood fill spreads past the edge of the area, so that it reaches
   * under soft, anti-aliased edges and leaves no light rim.
   */
  @SimpleProperty(description = "How many pixels FloodFill spreads under the soft edges of "
      + "lines, so that no light rim is left between the paint and the line. 0 turns it off.",
      category = PropertyCategory.BEHAVIOR)
  public int FillGap() {
    return fillGap;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "1")
  @SimpleProperty
  public void FillGap(int pixels) {
    fillGap = Math.max(0, Math.min(8, pixels));
  }

  private static int channelDistance(int a, int b) {
    int d = Math.abs(Color.alpha(a) - Color.alpha(b));
    d = Math.max(d, Math.abs(Color.red(a) - Color.red(b)));
    d = Math.max(d, Math.abs(Color.green(a) - Color.green(b)));
    return Math.max(d, Math.abs(Color.blue(a) - Color.blue(b)));
  }

  // Source-over compositing of top onto bottom, with an extra alpha factor for top.
  private static int over(int top, float topAlpha, int bottom) {
    float ta = Color.alpha(top) / 255f * topAlpha;
    float ba = Color.alpha(bottom) / 255f;
    float oa = ta + ba * (1 - ta);
    if (oa <= 0f) {
      return Color.TRANSPARENT;
    }
    int r = Math.round((Color.red(top) * ta + Color.red(bottom) * ba * (1 - ta)) / oa);
    int g = Math.round((Color.green(top) * ta + Color.green(bottom) * ba * (1 - ta)) / oa);
    int b = Math.round((Color.blue(top) * ta + Color.blue(bottom) * ba * (1 - ta)) / oa);
    return Color.argb(Math.round(oa * 255), r, g, b);
  }

  /**
   * Paints the area around (x, y) that has the same color, like a paint bucket.
   */
  @SimpleFunction(description = "Paints the closed area around the point (x, y) with a color, "
      + "like a paint bucket. Tolerance, from 0 to 100, also paints colors close to the one "
      + "touched. The paint goes on the active layer and fills right up to the lines, with no "
      + "gaps along soft edges (see FillGap).")
  public void FloodFill(int x, int y, @IsColor int color, int tolerance) {
    float density = $form().deviceDensity();
    int w = view.bitmap.getWidth();
    int h = view.bitmap.getHeight();
    int sx = (int) (x * density);
    int sy = (int) (y * density);
    if (sx < 0 || sy < 0 || sx >= w || sy >= h) {
      return;
    }
    int[] src = new int[w * h];
    try {
      Bitmap comp = view.compositeWithoutSprites();
      comp.getPixels(src, 0, w, 0, 0, w, h);
      comp.recycle();
    } catch (OutOfMemoryError e) {
      return;
    }
    int target = src[sy * w + sx];
    int tol = Math.max(0, Math.min(100, tolerance)) * 255 / 100;
    if (target == color && fillGap == 0) {
      return;
    }
    beginEdit();
    byte[] mask = new byte[w * h];
    int[] stack = new int[256];
    int sp = 0;
    stack[sp++] = sy * w + sx;
    while (sp > 0) {
      int p = stack[--sp];
      int py = p / w;
      int px = p % w;
      int row = py * w;
      if (mask[p] != 0 || channelDistance(src[p], target) > tol) {
        continue;
      }
      int lx = px;
      while (lx > 0 && mask[row + lx - 1] == 0 && channelDistance(src[row + lx - 1], target) <= tol) {
        lx--;
      }
      int rx = px;
      while (rx < w - 1 && mask[row + rx + 1] == 0
          && channelDistance(src[row + rx + 1], target) <= tol) {
        rx++;
      }
      for (int i = lx; i <= rx; i++) {
        mask[row + i] = 1;
      }
      for (int dy = -1; dy <= 1; dy += 2) {
        int ny = py + dy;
        if (ny < 0 || ny >= h) {
          continue;
        }
        int nrow = ny * w;
        boolean inRun = false;
        for (int i = lx; i <= rx; i++) {
          int q = nrow + i;
          boolean inside = mask[q] == 0 && channelDistance(src[q], target) <= tol;
          if (inside && !inRun) {
            if (sp == stack.length) {
              int[] bigger = new int[stack.length * 2];
              System.arraycopy(stack, 0, bigger, 0, sp);
              stack = bigger;
            }
            stack[sp++] = q;
          }
          inRun = inside;
        }
      }
    }
    // Spread under the soft edges of lines.
    for (int pass = 0; pass < fillGap; pass++) {
      byte mark = (byte) (pass + 2);
      for (int yy = 0; yy < h; yy++) {
        for (int xx = 0; xx < w; xx++) {
          int i = yy * w + xx;
          if (mask[i] != 0) {
            continue;
          }
          boolean touches = false;
          for (int dy = -1; dy <= 1 && !touches; dy++) {
            int ny = yy + dy;
            if (ny < 0 || ny >= h) {
              continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
              int nx = xx + dx;
              if (nx < 0 || nx >= w || (dx == 0 && dy == 0)) {
                continue;
              }
              byte m = mask[ny * w + nx];
              if (m != 0 && m != mark) {
                touches = true;
                break;
              }
            }
          }
          if (touches) {
            mask[i] = mark;
          }
        }
      }
    }
    int[] layer = new int[w * h];
    view.bitmap.getPixels(layer, 0, w, 0, 0, w, h);
    for (int i = 0; i < layer.length; i++) {
      byte m = mask[i];
      if (m == 0) {
        continue;
      }
      if (m == 1) {
        layer[i] = Color.alpha(color) == 255 ? color : over(color, 1f, layer[i]);
        continue;
      }
      int l = layer[i];
      int la = Color.alpha(l);
      if (la == 255) {
        continue;
      }
      if (la > 0) {
        // A soft line edge on this layer: put the paint under it.
        layer[i] = over(l, 1f, color);
      } else {
        // A soft edge drawn on another layer or the background: blend by how far
        // the pixel is from the filled color.
        float a = 1f - channelDistance(src[i], target) / 255f;
        if (a > 0.02f) {
          layer[i] = over(color, Math.min(1f, a), l);
        }
      }
    }
    view.bitmap.setPixels(layer, 0, w, 0, 0, w, h);
    view.invalidate();
  }


  // For extension components to
  // access the bitmap of the canvas

  public Bitmap getBitmap() {
    return view.createBitmap();
  }

  public Activity getContext() {
    return context;
  }

  // add a new custom gesture detector, typically by means of a component extension
  public void registerCustomGestureDetector(ExtensionGestureDetector detector) {
    // Log.i("Canvas", "Adding custom detector " + detector.toString());
    extensionGestureDetectors.add(detector);
  }

  public void removeCustomGestureDetector(Object detector) {
    extensionGestureDetectors.remove(detector);
  }


  // Methods related to getting the dimensions of this Canvas

  /**
   * Returns whether the layout associated with this view has been computed.
   * If so, {@link #Width()} and {@link #Height()} will be properly initialized.
   *
   * @return {@code true} if it is safe to call {@link #Width()} and {@link
   * #Height()}, {@code false} otherwise
   */
  public boolean ready() {
    return drawn;
  }

  // Implementation of container methods

  /**
   * Adds a sprite to this Canvas by placing it in {@link #sprites},
   * which it ensures remains sorted.
   *
   * @param sprite the sprite to add
   */
  void addSprite(Sprite sprite) {
    // Add before first element with greater Z value.
    // This ensures not only that items are in increasing Z value
    // but that sprites whose Z values are always equal are
    // ordered by creation time.  While we don't wish to guarantee
    // this behavior going forward, it does provide consistency
    // with how things worked before Z layering was added.
    for (int i = 0; i < sprites.size(); i++) {
      if (sprites.get(i).Z() > sprite.Z()) {
        sprites.add(i, sprite);
        return;
      }
    }

    // Add to end if it has the highest Z value.
    sprites.add(sprite);
  }

  /**
   * Removes a sprite from this Canvas.
   *
   * @param sprite the sprite to remove
   */
  void removeSprite(Sprite sprite) {
    sprites.remove(sprite);
  }

  /**
   * Updates the sorted set of Sprites and the screen when a Sprite's Z
   * property is changed.
   *
   * @param sprite the Sprite whose Z property has changed
   */
  void changeSpriteLayer(Sprite sprite) {
    removeSprite(sprite);
    addSprite(sprite);
    view.invalidate();
  }

  @Override
  public Activity $context() {
    return context;
  }

  @Override
  public Form $form() {
    return container.$form();
  }

  @Override
  public void $add(AndroidViewComponent component) {
    throw new UnsupportedOperationException("Canvas.$add() called");
  }

  @Override
  public List<? extends Component> getChildren(){
    return sprites;
  }

  @Override
  public void setChildWidth(AndroidViewComponent component, int width) {
    throw new UnsupportedOperationException("Canvas.setChildWidth() called");
  }

  @Override
  public void setChildHeight(AndroidViewComponent component, int height) {
    throw new UnsupportedOperationException("Canvas.setChildHeight() called");
  }

  @Override
  public void setChildNeedsLayout(AndroidViewComponent component) {
    throw new UnsupportedOperationException("Canvas.setChildNeedsLayout() called");
  }

  // Methods executed when a child sprite has changed its location or appearance

  /**
   * Indicates that a sprite has changed, triggering invalidation of the view
   * and a check for collisions.
   *
   * @param sprite the sprite whose location, size, or appearance has changed
   */
  void registerChange(Sprite sprite) {
    view.invalidate();
    findSpriteCollisions(sprite);
  }


  // Methods for detecting collisions

  /**
   * Checks if the given sprite now overlaps with or abuts any other sprite
   * or has ceased to do so.  If there is a sprite that is newly in collision
   * with it, {@link Sprite#CollidedWith(Sprite)} is called for each sprite
   * with the other sprite as an argument.  If two sprites that had been in
   * collision are no longer colliding,
   * {@link Sprite#NoLongerCollidingWith(Sprite)} is called for each sprite
   * with the other as an argument.   Collisions are only recognized between
   * sprites that are both
   * {@link com.google.appinventor.components.runtime.Sprite#Visible()}
   * and
   * {@link com.google.appinventor.components.runtime.Sprite#Enabled()}.
   *
   * @param movedSprite the sprite that has just changed position
   */
  protected void findSpriteCollisions(Sprite movedSprite) {
    for (Sprite sprite : sprites) {
      if (sprite != movedSprite) {
        // Check whether we already raised an event for their collision.
        if (movedSprite.CollidingWith(sprite)) {
          // If they no longer conflict, note that.
          if (!movedSprite.Visible() || !movedSprite.Enabled() ||
              !sprite.Visible() || !sprite.Enabled() ||
              !Sprite.colliding(sprite, movedSprite)) {
            movedSprite.NoLongerCollidingWith(sprite);
            sprite.NoLongerCollidingWith(movedSprite);
          } else {
            // If they still conflict, do nothing.
          }
        } else {
          // Check if they now conflict.
          if (movedSprite.Visible() && movedSprite.Enabled() &&
              sprite.Visible() && sprite.Enabled() &&
              Sprite.colliding(sprite, movedSprite)) {
            // If so, raise two CollidedWith events.
            movedSprite.CollidedWith(sprite);
            sprite.CollidedWith(movedSprite);
          } else {
            // If they still don't conflict, do nothing.
          }
        }
      }
    }
  }


  // Properties

 /**
  * Specifies the horizontal width of the `%type%`, measured in pixels.
  *
  * @internaldoc
  * The width can only be set to >0 or -1 (automatic) or -2 (fill parent)
  * or to a value less then or equal to LENGTH_PERCENT_TAG (which is later
  * converted to pixels.
  *
  * @param width
  */
  @Override
  @SimpleProperty
  // the bitmap routines will crash if the width is set to 0
  public void Width(int width) {
    if ((width > 0) || (width==LENGTH_FILL_PARENT) || (width==LENGTH_PREFERRED) ||
        (width <= LENGTH_PERCENT_TAG)) {
      super.Width(width);
    }
    else {
      container.$form().dispatchErrorOccurredEvent(this, "Width",
          ErrorMessages.ERROR_CANVAS_WIDTH_ERROR);
    }
  }

  /**
   * Specifies the `%type%`'s vertical height, measured in pixels.
   *
   * @internaldoc
   * The height can only be set to >0 or -1 (automatic) or -2 (fill parent) or
   * to a value less then or equal to LENGTH_PERCENT_TAG (which is later
   * converted to pixels.
   *
   * @param height
   */
  @Override
  @SimpleProperty
  // the bitmap routines will crash if the height is set to 0
   public void Height(int height) {
     if ((height > 0) || (height==LENGTH_FILL_PARENT) || (height==LENGTH_PREFERRED) ||
         (height <= LENGTH_PERCENT_TAG)) {
       super.Height(height);
     }
     else {
       container.$form().dispatchErrorOccurredEvent(this, "Height",
            ErrorMessages.ERROR_CANVAS_HEIGHT_ERROR);
    }
   }


  /**
   * Returns the button's background color as an alpha-red-green-blue
   * integer, i.e., {@code 0xAARRGGBB}.  An alpha of {@code 00}
   * indicates fully transparent and {@code FF} means opaque.
   *
   * @return background color in the format 0xAARRGGBB, which includes
   * alpha, red, green, and blue components
   */
  @SimpleProperty(
      description = "The color of the canvas background.",
      category = PropertyCategory.APPEARANCE)
  @IsColor
  public int BackgroundColor() {
    return backgroundColor;
  }

  /**
   * Specifies the Canvas's background color as an alpha-red-green-blue
   * integer, i.e., {@code 0xAARRGGBB}.  An alpha of {@code 00}
   * indicates fully transparent and {@code FF} means opaque.
   * The background color only shows if there is no background image.
   *
   * @param argb background color in the format 0xAARRGGBB, which
   * includes alpha, red, green, and blue components
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty
  public void BackgroundColor(int argb) {
    view.setBackgroundColor(argb);
  }

  /**
   * Returns the path of the canvas background image.
   *
   * @return  the path of the canvas background image
   */
  @SimpleProperty(
      description = "The name of a file containing the background image for the canvas",
      category = PropertyCategory.APPEARANCE)
  public String BackgroundImage() {
    return backgroundImagePath;
  }

  /**
   * Specifies the name of a file containing the background image for the `Canvas`.
   *
   * @internaldoc
   * <p/>See {@link MediaUtil#determineMediaSource} for information about what
   * a path can be.
   *
   * @param path  the path of the canvas background image
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_ASSET,
      defaultValue = "")
  @SimpleProperty
  public void BackgroundImage(@Asset String path) {
    view.setBackgroundImage(path);
  }

  /**
   * Specifies the backgound image in Base64 format
   * imageUrl will be in format of: iVBORw0KG...s//f+4z/6Z
   * @suppressdoc
   * @param imageUrl the base64 format for an image
   */
  @RequiresApi(api = android.os.Build.VERSION_CODES.FROYO)
  @SimpleProperty (
      description = "Set the background image in Base64 format. This requires API level >= 8. For "
          + "devices with API level less than 8, setting this will end up with an empty background."
  )
  public void BackgroundImageinBase64(String imageUrl) {
    if (SdkLevel.getLevel() >= SdkLevel.LEVEL_FROYO) {
      view.setBackgroundImageBase64(imageUrl);
    } else {
      view.setBackgroundImageBase64("");
    }

  }
  
  /**
   * Returns the movement threshold to differentiate a drag from a tap.
   *
   * @return tapThreshold : The number of pixels right, left, up, or down, a sequence of drags
   *     must move from the starting point to be considered a drag (instead of a touch).
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Set the number of pixels right, left, up or down, a sequence of drags must"
          + "move from the starting point to be considered a drag (instead of a touch)."
  )
  public int TapThreshold() {
    return tapThreshold;
  }

  /**
   * Specifies the movement threshold to differentiate a drag from a tap.
   *
   * @param threshold The number of pixels right, left, up, or down, a sequence of drags must
   *     move from the starting point to be considered a drag (instead of a touch).
   */
  @SimpleProperty
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_INTEGER,
      defaultValue = "15")
  public void TapThreshold(int threshold) {
    this.tapThreshold = threshold;
  }

  /**
   * Returns the currently specified paint color as an alpha-red-green-blue
   * integer, i.e., {@code 0xAARRGGBB}.  An alpha of {@code 00}
   * indicates fully transparent and {@code FF} means opaque.
   *
   * @return paint color in the format 0xAARRGGBB, which includes alpha,
   * red, green, and blue components
   */
  @SimpleProperty(
      description = "The color in which lines are drawn",
      category = PropertyCategory.APPEARANCE)
  @IsColor
  public int PaintColor() {
    return paintColor;
  }

  /**
   * Specifies the paint color as an alpha-red-green-blue integer,
   * i.e., {@code 0xAARRGGBB}.  An alpha of {@code 00} indicates fully
   * transparent and {@code FF} means opaque.
   *
   * @param argb paint color in the format 0xAARRGGBB, which includes
   * alpha, red, green, and blue components
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_BLACK)
  @SimpleProperty
  public void PaintColor(int argb) {
    paintColor = argb;
    changePaint(paint, argb);
  }

  private void changePaint(Paint paint, int argb) {
    if (argb == Component.COLOR_DEFAULT) {
      // The default paint color is black.
      PaintUtil.changePaint(paint, Component.COLOR_BLACK);
    } else if (argb == Component.COLOR_NONE) {
      PaintUtil.changePaintTransparent(paint);
    } else {
      PaintUtil.changePaint(paint, argb);
    }
  }

  @SimpleProperty(
      description = "The font size of text drawn on the canvas.",
      category = PropertyCategory.APPEARANCE)
  public float FontSize() {
    float scale = $form().deviceDensity();
    return paint.getTextSize() / scale;
  }

  /**
   * Specifies the font size of text drawn on the Canvas.
   * @param size
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_FLOAT,
      defaultValue = Component.FONT_DEFAULT_SIZE + "")
  @SimpleProperty
  public void FontSize(float size) {
    float scale = $form().deviceDensity();
    paint.setTextSize(size * scale);
  }

  /**
   * Returns the currently specified stroke width
   * @return width
   */
  @SimpleProperty(
      description = "The width of lines drawn on the canvas.",
      category = PropertyCategory.APPEARANCE)
  public float LineWidth() {
    return paint.getStrokeWidth() / $form().deviceDensity();
  }

  /**
   * Specifies the width of lines drawn on the Canvas.
   *
   * @param width
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_FLOAT,
      defaultValue = DEFAULT_LINE_WIDTH + "")
  @SimpleProperty
  public void LineWidth(float width) {
    paint.setStrokeWidth(width * $form().deviceDensity());
  }

  /**
   * Returns the alignment of the canvas's text: center, normal
   * (starting at the specified point in drawText()), or opposite
   * (ending at the specified point in drawText()).
   *
   * @return  one of {@link Component#ALIGNMENT_NORMAL},
   *          {@link Component#ALIGNMENT_CENTER} or
   *          {@link Component#ALIGNMENT_OPPOSITE}
   */
  @SimpleProperty(description = "Determines the alignment of the " +
      "text drawn by DrawText() or DrawAngle() with respect to the " +
      "point specified by that command: point at the left of the text, point at the center " +
      "of the text, or point at the right of the text.",
//    TODO: (Hal) Check that this is still correct for RTL languages.
      category = PropertyCategory.APPEARANCE,
      userVisible = true)
  public @Options(TextAlignment.class) int TextAlignment() {
    return textAlignment;
  }

  /**
   * Specifies the alignment of the canvas's text: center, normal
   * (starting at the specified point in {@link #DrawText} or
   * {@link #DrawTextAtAngle(String, int, int, float)}),
   * or opposite (ending at the specified point in
   * {@link #DrawText(String, int, int)} or
   * {@link #DrawTextAtAngle(String, int, int, float)}).
   *
   * @param alignment  one of {@link Component#ALIGNMENT_NORMAL},
   *                   {@link Component#ALIGNMENT_CENTER} or
   *                   {@link Component#ALIGNMENT_OPPOSITE}
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTALIGNMENT,
                    defaultValue = DEFAULT_TEXTALIGNMENT + "")
  @SimpleProperty(userVisible = true)
  public void TextAlignment(@Options(TextAlignment.class) int alignment) {
    this.textAlignment = alignment;
    switch (alignment) {
      case Component.ALIGNMENT_NORMAL:
        paint.setTextAlign(Paint.Align.LEFT);
        break;
      case Component.ALIGNMENT_CENTER:
        paint.setTextAlign(Paint.Align.CENTER);
        break;
      case Component.ALIGNMENT_OPPOSITE:
        paint.setTextAlign(Paint.Align.RIGHT);
        break;
    }
  }

  @SimpleProperty(description = 
      "Determines whether moves can extend beyond the canvas borders.  "  +
      " Default is false. This should normally be false, and the property " +
      "is provided for backwards compatibility.",
      category = PropertyCategory.BEHAVIOR,
      userVisible = true)
  public boolean ExtendMovesOutsideCanvas() {
    return extendMovesOutsideCanvas;
  }

  /**
   * @suppressdoc
   * @param extend
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "False")
  @SimpleProperty(userVisible = true)
  public void ExtendMovesOutsideCanvas(boolean extend){
    extendMovesOutsideCanvas = extend;   
  }

  // ---- Game world and camera ----

  /** The width of the game world, never smaller than the canvas. */
  int worldWidth() {
    return Math.max(worldWidth, Width());
  }

  /** The height of the game world, never smaller than the canvas. */
  int worldHeight() {
    return Math.max(worldHeight, Height());
  }

  float cameraX() {
    return cameraX;
  }

  float cameraY() {
    return cameraY;
  }

  private void clampCamera() {
    cameraX = Math.max(0, Math.min(cameraX, worldWidth() - Width()));
    cameraY = Math.max(0, Math.min(cameraY, worldHeight() - Height()));
  }

  private void updateCameraFollow() {
    if (followedSprite == null) {
      return;
    }
    cameraX = (float) (followedSprite.X() + followedSprite.Width() / 2.0 - Width() / 2.0);
    cameraY = (float) (followedSprite.Y() + followedSprite.Height() / 2.0 - Height() / 2.0);
    clampCamera();
  }

  /**
   * The width of the game world in pixels. The world can be wider than the canvas: the camera
   * shows the part of it that fits on the screen. 0 means the world is as wide as the canvas.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty
  public void WorldWidth(int width) {
    worldWidth = Math.max(0, width);
    clampCamera();
    view.invalidate();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The width of the game "
      + "world in pixels. The world can be wider than the canvas, and the camera shows the part "
      + "that fits on the screen. 0 means as wide as the canvas.")
  public int WorldWidth() {
    return worldWidth();
  }

  /**
   * The height of the game world in pixels. 0 means the world is as tall as the canvas.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty
  public void WorldHeight(int height) {
    worldHeight = Math.max(0, height);
    clampCamera();
    view.invalidate();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The height of the game "
      + "world in pixels. 0 means as tall as the canvas.")
  public int WorldHeight() {
    return worldHeight();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The x position in the "
      + "world of the left edge of the screen. Change it to scroll the world.")
  public float CameraX() {
    return cameraX;
  }

  @SimpleProperty
  public void CameraX(float x) {
    cameraX = x;
    clampCamera();
    view.invalidate();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The y position in the "
      + "world of the top edge of the screen. Change it to scroll the world.")
  public float CameraY() {
    return cameraY;
  }

  @SimpleProperty
  public void CameraY(float y) {
    cameraY = y;
    clampCamera();
    view.invalidate();
  }

  @SimpleFunction(description = "Makes the camera follow a sprite, keeping it in the middle of "
      + "the screen as far as the world allows.")
  public void FollowSprite(Sprite sprite) {
    followedSprite = sprite;
    updateCameraFollow();
    view.invalidate();
  }

  @SimpleFunction(description = "Stops the camera from following a sprite.")
  public void StopFollowing() {
    followedSprite = null;
  }

  @SimpleFunction(description = "Moves the camera so that the point (x, y) of the world is in "
      + "the middle of the screen.")
  public void CenterCameraOn(float x, float y) {
    cameraX = x - Width() / 2f;
    cameraY = y - Height() / 2f;
    clampCamera();
    view.invalidate();
  }

  @SimpleFunction(description = "Converts an x position on the screen to the world.")
  public float ScreenToWorldX(float x) {
    return x + cameraX;
  }

  @SimpleFunction(description = "Converts a y position on the screen to the world.")
  public float ScreenToWorldY(float y) {
    return y + cameraY;
  }

  void addTileMap(TileMap map) {
    if (!tileMaps.contains(map)) {
      tileMaps.add(map);
      view.invalidate();
    }
  }

  void removeTileMap(TileMap map) {
    tileMaps.remove(map);
    view.invalidate();
  }

  void addParallaxLayer(ParallaxLayer layer) {
    if (!parallaxLayers.contains(layer)) {
      parallaxLayers.add(layer);
      sortParallaxLayers();
    }
  }

  void removeParallaxLayer(ParallaxLayer layer) {
    parallaxLayers.remove(layer);
    view.invalidate();
  }

  void sortParallaxLayers() {
    java.util.Collections.sort(parallaxLayers, new java.util.Comparator<ParallaxLayer>() {
      @Override
      public int compare(ParallaxLayer a, ParallaxLayer b) {
        return Double.compare(a.ScrollFactor(), b.ScrollFactor());
      }
    });
    view.invalidate();
  }

  void invalidateView() {
    view.invalidate();
  }

  // Methods supporting event handling

  /**
   * When the user touches the canvas and then immediately lifts finger: provides
   * the (x,y) position of the touch, relative to the upper left of the canvas.  TouchedAnySprite
   * is true if the same touch also touched a sprite, and false otherwise.
   *
   * @param x  x-coordinate of the point that was touched
   * @param y  y-coordinate of the point that was touched
   * @param touchedAnySprite {@code true} if a sprite was touched, {@code false}
   *        otherwise
   */
  @SimpleEvent
  public void Touched(float x, float y, boolean touchedAnySprite) {
    EventDispatcher.dispatchEvent(this, "Touched", x, y, touchedAnySprite);
  }

  /**
   * When the user begins touching the canvas (places finger on canvas and
   * leaves it there): provides the (x,y) position of the touch, relative
   * to the upper left of the canvas
   *
   * @param x  x-coordinate of the point that was touched
   * @param y  y-coordinate of the point that was touched
   */
  @SimpleEvent
  public void TouchDown(float x, float y) {
    EventDispatcher.dispatchEvent(this, "TouchDown", x, y);
  }

  /**
   * When the user stops touching the canvas (lifts finger after a
   * TouchDown event): provides the (x,y) position of the touch, relative
   * to the upper left of the canvas
   *
   * @param x  x-coordinate of the point that was touched
   * @param y  y-coordinate of the point that was touched
   */
  @SimpleEvent
  public void TouchUp(float x, float y) {
    EventDispatcher.dispatchEvent(this, "TouchUp", x, y);
  }

  /**
   * When a fling gesture (quick swipe) is made on the canvas: provides
   * the (x,y) position of the start of the fling, relative to the upper
   * left of the canvas. Also provides the speed (pixels per millisecond) and heading
   * (-180 to 180 degrees) of the fling, as well as the x velocity and y velocity
   * components of the fling's vector. The value "flungSprite" is true if a sprite
   * was located near the the starting point of the fling gesture.
   *
   * @param x  x-coordinate of touched point
   * @param y  y-coordinate of touched point
   * @param speed  the speed of the fling sqrt(xspeed^2 + yspeed^2)
   * @param heading  the heading of the fling
   * @param xvel  the speed in x-direction of the fling
   * @param yvel  the speed in y-direction of the fling
   * @param flungSprite  {@code true} if a sprite was flung,
   *        {@code false} otherwise
   *
   */
  @SimpleEvent
  public void Flung(float x, float y, float speed, float heading,float xvel, float yvel,
      boolean flungSprite) {
    EventDispatcher.dispatchEvent(this, "Flung", x, y, speed, heading, xvel, yvel, flungSprite);
  }

/**
   * When the user does a drag from one point (prevX, prevY) to
   * another (x, y).  The pair (startX, startY) indicates where the
   * user first touched the screen, and "draggedAnySprite" indicates whether a
   * sprite is being dragged.
   *
   * @param startX the starting x-coordinate
   * @param startY the starting y-coordinate
   * @param prevX the previous x-coordinate (possibly equal to startX)
   * @param prevY the previous y-coordinate (possibly equal to startY)
   * @param currentX the current x-coordinate
   * @param currentY the current y-coordinate
   * @param draggedAnySprite {@code true} if
   *        {@link Sprite#Dragged(float, float, float, float, float, float)}
   *        was called for one or more sprites for this segment, {@code false}
   *        otherwise
   */
  @SimpleEvent
  public void Dragged(float startX, float startY, float prevX, float prevY,
                      float currentX, float currentY, boolean draggedAnySprite) {
    EventDispatcher.dispatchEvent(this, "Dragged", startX, startY,
                                  prevX, prevY, currentX, currentY, draggedAnySprite);
  }

  // Functions

  /**
   * Clears the canvas, without removing the background image, if one
   * was provided.
   */
  @SimpleFunction(description = "Clears anything drawn on this Canvas but " +
      "not any background color or image.")
  public void Clear() {
    undoStack.clear();
    redoStack.clear();
    view.clearDrawingLayer();
  }

  /**
   * Draws a point at the given coordinates on the canvas.
   *
   * @param x  x coordinate
   * @param y  y coordinate
   */
  @SimpleFunction
  public void DrawPoint(int x, int y) {
    beginEdit();
    float correctedX = x * $form().deviceDensity();
    float correctedY = y * $form().deviceDensity();
    view.canvas.drawPoint(correctedX, correctedY, paint);
    view.invalidate();
  }

 /**
   * Draws a circle (filled in) with the given radius centered at the given coordinates on the
   * Canvas.
   *
   * @param centerX  x-coordinate of the center of the circle
   * @param centerY  y-coordinate of the center of the circle
   * @param radius  radius of the circle
   * @param fill  true for filled circle; false for circle outline
   */
  @SimpleFunction
  public void DrawCircle(int centerX, int centerY, float radius, boolean fill) {
    beginEdit();
    float correctedX = centerX * $form().deviceDensity();
    float correctedY = centerY * $form().deviceDensity();
    float correctedR = radius * $form().deviceDensity();
    Paint p = new Paint(paint);
    p.setStyle(fill ? Paint.Style.FILL : Paint.Style.STROKE);
    view.canvas.drawCircle(correctedX, correctedY, correctedR, p);
    view.invalidate();
  }

  /**
   * Draws a line between the given coordinates on the canvas.
   *
   * @param x1  x coordinate of first point
   * @param y1  y coordinate of first point
   * @param x2  x coordinate of second point
   * @param y2  y coordinate of second point
   */
  @SimpleFunction
  public void DrawLine(int x1, int y1, int x2, int y2) {
    beginEdit();
    float correctedX1 = x1 * $form().deviceDensity();
    float correctedY1 = y1 * $form().deviceDensity();
    float correctedX2 = x2 * $form().deviceDensity();
    float correctedY2 = y2 * $form().deviceDensity();
    view.canvas.drawLine(correctedX1, correctedY1, correctedX2, correctedY2, paint);
    view.invalidate();
  }

  /**
   * Draws a shape on the canvas.
   * pointList should be a list contains sub-lists with two number which represents a coordinate.
   * The first point and last point does not need to be the same. e.g. ((x1 y1) (x2 y2) (x3 y3))
   * When fill is true, the shape will be filled.
   *
   * @param pointList  A list of points, should contains sub-lists with two number which represents a coordinate.
   *                   The first point and last point does not need to be the same. e.g. ((x1 y1) (x2 y2) (x3 y3))
   * @param fill  true for filled shape; false for shape outline
   */
  @SimpleFunction(description = 
      "Draws a shape on the canvas. " +
      "pointList should be a list contains sub-lists with two number which represents a coordinate. " +
      "The first point and last point does not need to be the same. e.g. ((x1 y1) (x2 y2) (x3 y3)) " +
      "When fill is true, the shape will be filled.")
  public void DrawShape(YailList pointList, boolean fill) {
    beginEdit();
    Path path;
    try {
      path = parsePath(parsePointList(pointList));
    } catch (IllegalArgumentException e) {
      $form().dispatchErrorOccurredEvent(this, "DrawShape", ErrorMessages.ERROR_CANVAS_DRAW_SHAPE_BAD_ARGUMENT);
      return;
    }
    path.close();
    Paint p = new Paint(paint);
    p.setStyle(fill ? Paint.Style.FILL : Paint.Style.STROKE);
    view.canvas.drawPath(path, p);
    view.invalidate();
  }

  private Path parsePath(float[][] points) throws IllegalArgumentException {
    if (points == null || points.length == 0) {
      throw new IllegalArgumentException();
    }
    float scalingFactor = $form().deviceDensity();

    Path path = new Path();
    path.moveTo(points[0][0] * scalingFactor, points[0][1] * scalingFactor);
    for (int i = 1; i < points.length; i++) {
      path.lineTo(points[i][0] * scalingFactor, points[i][1] * scalingFactor);
    }

    return path;
  }

  private float[][] parsePointList(YailList pointList) throws IllegalArgumentException {
    if (pointList == null || pointList.size() == 0) {
      throw new IllegalArgumentException();
    }
    float[][] points = new float[pointList.size()][2];
    int index = 0;
    YailList pointYailList;
    for (Object pointObject : pointList.toArray()) {
      if (pointObject instanceof YailList) {
        pointYailList = (YailList) pointObject;
        if (pointYailList.size() == 2) {
          try {
            points[index][0] = Float.parseFloat(pointYailList.getString(0));
            points[index][1] = Float.parseFloat(pointYailList.getString(1));
            index++;
          } catch (NullPointerException e) {
            throw new IllegalArgumentException(e.fillInStackTrace());
          } catch (NumberFormatException e) {
            throw new IllegalArgumentException(e.fillInStackTrace());
          }
        } else {
          throw new IllegalArgumentException("length of item YailList("+ index +") is not 2");
        }
      } else {
        throw new IllegalArgumentException("item("+ index +") in YailList is not a YailList");
      }
    }
    return points;
  }

  /**
   * Draw an arc on Canvas, by drawing an arc from a specified oval (specified by left, top, right & bottom).
   * Start angle is 0 when heading to the right, and increase when rotate clockwise.
   * When useCenter is true, a sector will be drawed instead of an arc.
   * When fill is true, a filled arc (or sector) will be drawed instead of just an outline.
   * 
   * @param left   the left end of the oval
   * @param top    the top of the oval
   * @param right  the right end of the oval
   * @param bottom the bottom of the oval
   * @param startAngle the start angle of the arc, rightward as 0, clockwise as positive, in degree
   * @param sweepAngle the sweep angle of the arc, clockwise as positive, in degree
   * @param useCenter  fill a sector instead of just an arc (when true)
   * @param fill  true for filled arc (or sector); false for outline only
   */
  @SimpleFunction(description = 
      "Draw an arc on Canvas, by drawing an arc from a specified oval (specified by left, top, right & bottom). " +
      "Start angle is 0 when heading to the right, and increase when rotate clockwise. " +
      "When useCenter is true, a sector will be drawed instead of an arc. " +
      "When fill is true, a filled arc (or sector) will be drawed instead of just an outline.")
  public void DrawArc(int left, int top, int right, int bottom, 
      float startAngle, float sweepAngle, boolean useCenter, boolean fill) {
    beginEdit();
    float scalingFactor = $form().deviceDensity();
    Paint p = new Paint(paint);
    p.setStyle(fill ? Paint.Style.FILL : Paint.Style.STROKE);
    view.canvas.drawArc(
      new RectF(scalingFactor * left, scalingFactor * top,
                scalingFactor * right, scalingFactor * bottom),
      startAngle, sweepAngle, useCenter, p);
    view.invalidate();
  }

  /**
   * Draws the specified text relative to the specified coordinates
   * using the values of the {@link #FontSize(float)} and
   * {@link #TextAlignment(int)} properties.
   *
   * @param text the text to draw
   * @param x the x-coordinate of the origin
   * @param y the y-coordinate of the origin
   */
  @SimpleFunction(description = "Draws the specified text relative to the specified coordinates "
      + "using the values of the FontSize and TextAlignment properties.")
  public void DrawText(String text, int x, int y) {
    beginEdit();
    float fontScalingFactor = $form().deviceDensity();
    float correctedX = x * fontScalingFactor;
    float correctedY = y * fontScalingFactor;
    view.canvas.drawText(text, correctedX, correctedY, paint);
    view.invalidate();
  }

  /**
   * Draws the specified text starting at the specified coordinates
   * at the specified angle using the values of the {@link #FontSize(float)} and
   * {@link #TextAlignment(int)} properties.
   *
   * @param text the text to draw
   * @param x the x-coordinate of the origin
   * @param y the y-coordinate of the origin
   * @param angle the angle (in degrees) at which to draw the text
   */
  @SimpleFunction(description = "Draws the specified text starting at the specified coordinates "
      + "at the specified angle using the values of the FontSize and TextAlignment properties.")
  public void DrawTextAtAngle(String text, int x, int y, float angle) {
    beginEdit();
    int correctedX = (int) (x * $form().deviceDensity());
    int correctedY = (int) (y * $form().deviceDensity());
    view.drawTextAtAngle(text, correctedX, correctedY, angle);
  }

  /**
   * Gets the color of the given pixel, ignoring sprites.
   *
   * @param x the x-coordinate
   * @param y the y-coordinate
   * @return the color at that location as an alpha-red-blue-green integer,
   *         or {@link Component#COLOR_NONE} if that point is not on this Canvas
   */
  @SimpleFunction(description = "Gets the color of the specified point. "
      + "This includes the background and any drawn points, lines, or "
      + "circles but not sprites.")
  @IsColor
  public int GetBackgroundPixelColor(int x, int y) {
    int correctedX = (int) (x * $form().deviceDensity());
    int correctedY = (int) (y * $form().deviceDensity());
    return view.getBackgroundPixelColor(correctedX, correctedY);
  }

  /**
   * Sets the color of the given pixel.  This has no effect if the
   * coordinates are out of bounds.
   *
   * @param x the x-coordinate
   * @param y the y-coordinate
   * @param color the color as an alpha-red-blue-green integer
   */
  @SimpleFunction(description = "Sets the color of the specified point. "
      + "This differs from DrawPoint by having an argument for color.")
  public void SetBackgroundPixelColor(int x, int y, @IsColor int color) {
    beginEdit();
    Paint pixelPaint = new Paint();
    PaintUtil.changePaint(pixelPaint, color);
    int correctedX = (int) (x * $form().deviceDensity());
    int correctedY = (int) (y * $form().deviceDensity());
    view.canvas.drawPoint(correctedX, correctedY, pixelPaint);
    view.invalidate();
  }

  /**
   * Gets the color of the given pixel, including sprites.
   *
   * @param x the x-coordinate
   * @param y the y-coordinate
   * @return the color at that location as an alpha-red-blue-green integer,
   *         or {@link Component#COLOR_NONE} if that point is not on this Canvas
   */
  @SimpleFunction(description = "Gets the color of the specified point.")
  @IsColor
  public int GetPixelColor(int x, int y) {
    int correctedX = (int) (x * $form().deviceDensity());
    int correctedY = (int) (y * $form().deviceDensity());
    return view.getPixelColor(correctedX, correctedY);
  }

  /**
   * Saves a picture of this Canvas to the device's external storage.
   * If an error occurs, the Screen's ErrorOccurred event will be called.
   *
   * @return the full path name of the saved file, or the empty string if the
   *         save failed
   */
  @UsesPermissions({WRITE_EXTERNAL_STORAGE})
  @SimpleFunction(description = "Saves a picture of this Canvas to the " +
       "device's external storage. If an error occurs, the Screen's ErrorOccurred " +
       "event will be called.")
  public String Save() {
    return saveFile(FileUtil.getScopedPictureFile($form(), "png"),
        Bitmap.CompressFormat.PNG, "Save");
  }

  /**
   * Saves a picture of this Canvas to the device's external storage in the file
   * named fileName. fileName must end with one of ".jpg", ".jpeg", or ".png"
   * (which determines the file type: JPEG, or PNG).
   *
   * @return the full path name of the saved file, or the empty string if the
   *         save failed
   */
  @UsesPermissions({WRITE_EXTERNAL_STORAGE})
  @SimpleFunction(description =  "Saves a picture of this Canvas to the device's " +
   "external storage in the file " +
   "named fileName. fileName must end with one of .jpg, .jpeg, or .png, " +
   "which determines the file type.")
  public String SaveAs(String fileName) {
    // Figure out desired file format
    Bitmap.CompressFormat format;
    if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
      format = Bitmap.CompressFormat.JPEG;
    } else if (fileName.endsWith(".png")) {
      format = Bitmap.CompressFormat.PNG;
    } else if (!fileName.contains(".")) {  // make PNG the default to match Save behavior
      fileName = fileName + ".png";
      format = Bitmap.CompressFormat.PNG;
    } else {
      container.$form().dispatchErrorOccurredEvent(this, "SaveAs",
          ErrorMessages.ERROR_MEDIA_IMAGE_FILE_FORMAT);
      return "";
    }
    return saveFile(new ScopedFile(form.DefaultFileScope(), fileName), format, "SaveAs");
  }

  // Helper method for Save and SaveAs
  private String saveFile(ScopedFile scopedFile, final Bitmap.CompressFormat format,
      String method) {
    if (!havePermission && FileUtil.needsWritePermission(scopedFile)) {
      form.askPermission(WRITE_EXTERNAL_STORAGE, new PermissionResultHandler() {
        @Override
        public void HandlePermissionResponse(String permission, boolean granted) {
          havePermission = granted;
        }
      });
      throw new StopBlocksExecution();
    }

    final Synchronizer<Boolean> result = new Synchronizer<>();
    new FileWriteOperation(form, this, method, scopedFile, false, false) {
      @Override
      protected boolean process(OutputStream stream) {
        Bitmap bitmap = view.completeBitmap == null ? view.createBitmap() : view.completeBitmap;
        result.wakeup(bitmap.compress(format, 100, stream));
        return true;
      }
    }.run();

    if (result.getThrowable() instanceof FileNotFoundException) {
      container.$form().dispatchErrorOccurredEvent(this, method,
          ErrorMessages.ERROR_MEDIA_CANNOT_OPEN,
          FileUtil.resolveFileName(form, scopedFile));
    } else if (result.getThrowable() instanceof IOException) {
      container.$form().dispatchErrorOccurredEvent(this, method,
          ErrorMessages.ERROR_MEDIA_FILE_ERROR, result.getThrowable().getMessage());
    } else if (result.getThrowable() instanceof PermissionException) {
      container.$form().dispatchPermissionDeniedEvent(this, method,
          (PermissionException) result.getThrowable());
    } else if (result.getThrowable() instanceof FileUtil.FileException) {
      container.$form().dispatchErrorOccurredEvent(this, method,
          ((FileUtil.FileException) result.getThrowable()).getErrorMessageNumber());
    } else if (result.getResult()) {
      return FileUtil.resolveFileName(form, scopedFile);
    }
    return "";
  }

  class FlingGestureListener extends GestureDetector.SimpleOnGestureListener {
    @Override
    public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX,
        float velocityY) {
      float x = Math.max(0, (int)(e1.getX() / $form().deviceDensity())) + cameraX;
      float y = Math.max(0, (int)(e1.getY() / $form().deviceDensity())) + cameraY;

      // Normalize the velocity: Change from pixels/sec to pixels/ms
      float vx = velocityX / FLING_INTERVAL;
      float vy = velocityY / FLING_INTERVAL;

      float speed = (float) Math.sqrt(vx * vx + vy * vy);
      float heading = (float) -Math.toDegrees(Math.atan2(vy, vx));

      int width = worldWidth();
      int height = worldHeight();

      // Also make sure that by adding or subtracting a half finger that
      // we don't go out of bounds.
      BoundingBox rect = new BoundingBox(
          Math.max(0, (int) x - MotionEventParser.HALF_FINGER_HEIGHT),
          Math.max(0, (int) y - MotionEventParser.HALF_FINGER_WIDTH),
          Math.min(width - 1, (int) x + MotionEventParser.HALF_FINGER_WIDTH),
          Math.min(height - 1, (int) y + MotionEventParser.HALF_FINGER_HEIGHT));

      boolean spriteHandledFling = false;

      for (Sprite sprite : sprites) {
        if (sprite.Enabled() && sprite.Visible() &&
            sprite.intersectsWith(rect)) {
          sprite.Flung(x, y, speed, heading, vx, vy);
          spriteHandledFling = true;
        }
      }
      Flung(x, y, speed, heading, vx, vy, spriteHandledFling);
      return true;
    }
  }
}
