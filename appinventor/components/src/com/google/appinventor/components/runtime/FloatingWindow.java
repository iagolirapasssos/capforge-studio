// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;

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
import com.google.appinventor.components.runtime.util.MediaUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * Makes the app float. It shows a round bubble that can be dragged around the screen, and it
 * can lift any visible component (a whole arrangement too) out of the screen into a small
 * floating window. With the "display over other apps" permission, the bubble and the floating
 * windows stay on top of other apps after the user leaves the app, and tapping the bubble
 * brings the app back.
 */
@DesignerComponent(version = YaVersion.FLOATINGWINDOW_COMPONENT_VERSION,
    description = "Makes the app float: a draggable bubble, and any visible component lifted "
        + "into a floating window. With the display over other apps permission (Android), "
        + "they stay on top of other apps when the user leaves the app. On iOS, apps cannot "
        + "draw over other apps, so the bubble and floating windows work inside the app.",
    category = ComponentCategory.USERINTERFACE,
    nonVisible = true,
    iconName = "images/floatingWindow.svg")
@SimpleObject
@UsesPermissions(permissionNames = "android.permission.SYSTEM_ALERT_WINDOW")
public class FloatingWindow extends AndroidNonvisibleComponent
    implements OnPauseListener, OnResumeListener, OnDestroyListener {

  /** A dragged view that tells a tap from a drag, so buttons inside still work. */
  private final class DragFrame extends FrameLayout {
    private final int slop;
    private float downX, downY, startX, startY;
    private boolean dragging;
    private final boolean isBubble;
    private final Component component;

    DragFrame(Context context, boolean isBubble, Component component) {
      super(context);
      this.isBubble = isBubble;
      this.component = component;
      slop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    private boolean track(MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          downX = e.getRawX();
          downY = e.getRawY();
          startX = posX(this);
          startY = posY(this);
          dragging = false;
          return false;
        case MotionEvent.ACTION_MOVE:
          float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
          if (!dragging && Math.hypot(dx, dy) > slop) {
            dragging = true;
          }
          if (dragging) {
            place(this, Math.round(startX + dx), Math.round(startY + dy));
          }
          return dragging;
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
          if (dragging) {
            dragging = false;
            if (snapToEdge) {
              snap(this);
            }
            int x = Math.round(posX(this) / density()), y = Math.round(posY(this) / density());
            if (isBubble) {
              BubbleMoved(x, y);
            } else {
              FloatingMoved(component, x, y);
            }
            return true;
          }
          if (isBubble && e.getActionMasked() == MotionEvent.ACTION_UP) {
            bubbleTapped();
          }
          return false;
        default:
          return dragging;
      }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
      return track(e) || isBubble;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
      track(e);
      return true;
    }
  }

  private static final class Docked {
    ViewGroup parent;
    int index;
    ViewGroup.LayoutParams params;
    DragFrame frame;
  }

  private final WindowManager windowManager;
  private final Map<Component, Docked> floating = new HashMap<>();
  private DragFrame bubble;
  private boolean bubbleAuto;
  private boolean inBackground;
  private boolean lastPermission;
  private String bubbleImage = "";
  private int bubbleSize = 56;
  private int bubbleColor = 0xFF2563EB;
  private boolean showInBackground = false;
  private boolean floatOutsideApp = false;
  private boolean snapToEdge = true;

  public FloatingWindow(ComponentContainer container) {
    super(container.$form());
    windowManager = (WindowManager) form.getSystemService(Context.WINDOW_SERVICE);
    form.registerForOnPause(this);
    form.registerForOnResume(this);
    form.registerForOnDestroy(this);
    lastPermission = CanDrawOverlays();
  }

  // Positions and windows

  private float density() {
    return form.deviceDensity();
  }

  private boolean inWindow(View v) {
    return v.getLayoutParams() instanceof WindowManager.LayoutParams;
  }

  private float posX(View v) {
    return inWindow(v) ? ((WindowManager.LayoutParams) v.getLayoutParams()).x : v.getX();
  }

  private float posY(View v) {
    return inWindow(v) ? ((WindowManager.LayoutParams) v.getLayoutParams()).y : v.getY();
  }

  private int screenWidth() {
    return form.getResources().getDisplayMetrics().widthPixels;
  }

  private int screenHeight() {
    return form.getResources().getDisplayMetrics().heightPixels;
  }

  private void place(View v, int x, int y) {
    int w = Math.max(v.getWidth(), 1), h = Math.max(v.getHeight(), 1);
    x = Math.max(0, Math.min(x, screenWidth() - w));
    y = Math.max(0, Math.min(y, screenHeight() - h));
    if (inWindow(v)) {
      WindowManager.LayoutParams p = (WindowManager.LayoutParams) v.getLayoutParams();
      p.x = x;
      p.y = y;
      try {
        windowManager.updateViewLayout(v, p);
      } catch (IllegalArgumentException e) {
        // the window was already removed
      }
    } else {
      v.setX(x);
      v.setY(y);
    }
  }

  private void snap(View v) {
    int w = v.getWidth();
    float x = posX(v);
    place(v, x + w / 2f < screenWidth() / 2f ? 0 : screenWidth() - w, Math.round(posY(v)));
  }

  private FrameLayout content() {
    return (FrameLayout) form.findViewById(android.R.id.content);
  }

  /** Shows a view on top: over other apps when allowed and wanted, otherwise over the screen. */
  private void attach(View v, int w, int h, int x, int y, boolean outside) {
    if (outside && CanDrawOverlays()) {
      int type = Build.VERSION.SDK_INT >= 26
          ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
          : WindowManager.LayoutParams.TYPE_PHONE;
      WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h, type,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
              | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
          PixelFormat.TRANSLUCENT);
      p.gravity = Gravity.TOP | Gravity.LEFT;
      p.x = x;
      p.y = y;
      windowManager.addView(v, p);
    } else {
      content().addView(v, new FrameLayout.LayoutParams(w, h));
      v.setX(x);
      v.setY(y);
    }
    if (Build.VERSION.SDK_INT >= 21) {
      v.setElevation(12 * density());
    }
  }

  private void detach(View v) {
    if (v == null) {
      return;
    }
    if (inWindow(v)) {
      try {
        windowManager.removeView(v);
      } catch (IllegalArgumentException e) {
        // already gone
      }
    } else if (v.getParent() instanceof ViewGroup) {
      ((ViewGroup) v.getParent()).removeView(v);
    }
  }

  // Bubble

  private void buildBubble(boolean outside) {
    removeBubble();
    int size = Math.round(bubbleSize * density());
    bubble = new DragFrame(form, true, null);
    GradientDrawable round = new GradientDrawable();
    round.setShape(GradientDrawable.OVAL);
    round.setColor(bubbleColor);
    bubble.setBackground(round);
    if (Build.VERSION.SDK_INT >= 21) {
      bubble.setClipToOutline(true);
    }
    ImageView icon = new ImageView(form);
    icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
    if (!bubbleImage.isEmpty()) {
      try {
        BitmapDrawable d = MediaUtil.getBitmapDrawable(form, bubbleImage);
        icon.setImageDrawable(d);
      } catch (Exception e) {
        // keep the plain colored bubble
      }
    } else {
      try {
        icon.setImageDrawable(form.getPackageManager().getApplicationIcon(form.getPackageName()));
        int pad = size / 5;
        icon.setPadding(pad, pad, pad, pad);
      } catch (Exception e) {
        // keep the plain colored bubble
      }
    }
    bubble.addView(icon, new FrameLayout.LayoutParams(size, size));
    attach(bubble, size, size, screenWidth() - size, screenHeight() / 3, outside);
  }

  private void removeBubble() {
    detach(bubble);
    bubble = null;
    bubbleAuto = false;
  }

  private void bubbleTapped() {
    boolean wasBackground = inBackground;
    BubbleClick();
    if (wasBackground && bubbleAuto) {
      BringAppToFront();
    }
  }

  // Lifecycle

  @Override
  public void onPause() {
    inBackground = true;
    if (showInBackground && bubble == null && CanDrawOverlays()) {
      buildBubble(true);
      bubbleAuto = true;
    }
  }

  @Override
  public void onResume() {
    inBackground = false;
    if (bubbleAuto) {
      removeBubble();
    }
    boolean now = CanDrawOverlays();
    if (now != lastPermission) {
      lastPermission = now;
      OverlayPermissionChanged(now);
    }
  }

  @Override
  public void onDestroy() {
    removeBubble();
    for (Docked d : floating.values()) {
      detach(d.frame);
    }
    floating.clear();
  }

  // Designer properties

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_ASSET, defaultValue = "")
  @SimpleProperty(description = "The picture inside the bubble. With no picture, the bubble "
      + "shows the app's icon.")
  public void BubbleImage(String path) {
    bubbleImage = path == null ? "" : path;
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String BubbleImage() {
    return bubbleImage;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "56")
  @SimpleProperty(description = "The size of the bubble, in pixels.")
  public void BubbleSize(int size) {
    bubbleSize = Math.max(24, size);
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int BubbleSize() {
    return bubbleSize;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFF2563EB")
  @SimpleProperty(description = "The color of the bubble behind its picture.")
  public void BubbleColor(int argb) {
    bubbleColor = argb;
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int BubbleColor() {
    return bubbleColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "False")
  @SimpleProperty(description = "Shows the bubble over other apps while the user is away from "
      + "the app. Tapping it brings the app back. Needs the display over other apps "
      + "permission.")
  public void ShowBubbleInBackground(boolean value) {
    showInBackground = value;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean ShowBubbleInBackground() {
    return showInBackground;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "Floating windows stay on top of other apps when the user "
      + "leaves the app. Needs the display over other apps permission; without it they "
      + "float inside the app.")
  public void FloatOutsideApp(boolean value) {
    floatOutsideApp = value;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean FloatOutsideApp() {
    return floatOutsideApp;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "After a drag, the bubble and floating windows move to the "
      + "nearest side of the screen.")
  public void SnapToEdge(boolean value) {
    snapToEdge = value;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean SnapToEdge() {
    return snapToEdge;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Whether the app may display over other apps.")
  public boolean CanDrawOverlays() {
    return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(form);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Whether the bubble is showing.")
  public boolean BubbleVisible() {
    return bubble != null;
  }

  // Methods

  @SimpleFunction(description = "Opens the phone's settings page where the user can let the "
      + "app display over other apps. OverlayPermissionChanged runs when they come back.")
  public void RequestOverlayPermission() {
    if (CanDrawOverlays()) {
      OverlayPermissionChanged(true);
      return;
    }
    Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:" + form.getPackageName()));
    form.startActivity(intent);
  }

  @SimpleFunction(description = "Shows the bubble now.")
  public void ShowBubble() {
    buildBubble(floatOutsideApp);
  }

  @SimpleFunction(description = "Hides the bubble.")
  public void HideBubble() {
    removeBubble();
  }

  @SimpleFunction(description = "Moves the bubble to x, y, in pixels.")
  public void MoveBubble(int x, int y) {
    if (bubble != null) {
      place(bubble, Math.round(x * density()), Math.round(y * density()));
    }
  }

  @SimpleFunction(description = "Lifts a visible component, such as an arrangement with "
      + "other components inside, out of the screen into a floating window at x, y. The user "
      + "can drag it by any part, and its buttons keep working. Width and height are in "
      + "pixels; 0 keeps the component's own size.")
  public void FloatComponent(AndroidViewComponent component, int x, int y, int width,
      int height) {
    if (component == null || floating.containsKey(component)) {
      return;
    }
    View v = component.getView();
    Docked d = new Docked();
    if (v.getParent() instanceof ViewGroup) {
      d.parent = (ViewGroup) v.getParent();
      d.index = d.parent.indexOfChild(v);
      d.params = v.getLayoutParams();
      d.parent.removeView(v);
    }
    d.frame = new DragFrame(form, false, component);
    int w = width > 0 ? Math.round(width * density()) : ViewGroup.LayoutParams.WRAP_CONTENT;
    int h = height > 0 ? Math.round(height * density()) : ViewGroup.LayoutParams.WRAP_CONTENT;
    d.frame.addView(v, new FrameLayout.LayoutParams(w, h));
    GradientDrawable card = new GradientDrawable();
    card.setColor(0xFFFFFFFF);
    card.setCornerRadius(12 * density());
    d.frame.setBackground(card);
    if (Build.VERSION.SDK_INT >= 21) {
      d.frame.setClipToOutline(true);
    }
    floating.put(component, d);
    attach(d.frame, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
        Math.round(x * density()), Math.round(y * density()), floatOutsideApp);
  }

  @SimpleFunction(description = "Puts a floating component back where it was on the screen.")
  public void DockComponent(AndroidViewComponent component) {
    Docked d = floating.remove(component);
    if (d == null) {
      return;
    }
    View v = component.getView();
    d.frame.removeView(v);
    detach(d.frame);
    if (d.parent != null) {
      d.parent.addView(v, Math.min(d.index, d.parent.getChildCount()), d.params);
    }
  }

  @SimpleFunction(description = "Moves a floating component to x, y, in pixels.")
  public void MoveFloating(AndroidViewComponent component, int x, int y) {
    Docked d = floating.get(component);
    if (d != null) {
      place(d.frame, Math.round(x * density()), Math.round(y * density()));
    }
  }

  @SimpleFunction(description = "Whether the component is floating now.")
  public boolean IsFloating(AndroidViewComponent component) {
    return floating.containsKey(component);
  }

  @SimpleFunction(description = "Brings the app back to the front, for example from the "
      + "bubble's click while the user is in another app.")
  public void BringAppToFront() {
    Intent intent = new Intent(form, form.getClass());
    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NEW_TASK);
    form.startActivity(intent);
  }

  // Events

  @SimpleEvent(description = "The user tapped the bubble.")
  public void BubbleClick() {
    EventDispatcher.dispatchEvent(this, "BubbleClick");
  }

  @SimpleEvent(description = "The user dragged the bubble to x, y.")
  public void BubbleMoved(int x, int y) {
    EventDispatcher.dispatchEvent(this, "BubbleMoved", x, y);
  }

  @SimpleEvent(description = "The user dragged a floating component to x, y.")
  public void FloatingMoved(Component component, int x, int y) {
    EventDispatcher.dispatchEvent(this, "FloatingMoved", component, x, y);
  }

  @SimpleEvent(description = "The display over other apps permission was granted or taken "
      + "away.")
  public void OverlayPermissionChanged(boolean granted) {
    EventDispatcher.dispatchEvent(this, "OverlayPermissionChanged", granted);
  }
}
