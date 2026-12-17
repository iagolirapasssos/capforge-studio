// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2021 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewOutlineProvider;

import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.SimplePropertyCopier;
import com.google.appinventor.components.common.ComponentConstants;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.runtime.util.ErrorMessages;

/**
 * Underlying base class for all components with views; not accessible to Simple programmers.
 *
 * <p>Provides implementations for standard properties and events.
 *
 */
@SimpleObject
public abstract class AndroidViewComponent extends VisibleComponent {

  protected final ComponentContainer container;

  private int percentWidthHolder = LENGTH_UNKNOWN;
  private int percentHeightHolder = LENGTH_UNKNOWN;
  private int lastSetWidth = LENGTH_UNKNOWN;
  private int lastSetHeight = LENGTH_UNKNOWN;

  private int column = ComponentConstants.DEFAULT_ROW_COLUMN;
  private int row = ComponentConstants.DEFAULT_ROW_COLUMN;

  private int left = ComponentConstants.DEFAULT_X_Y;
  private int top = ComponentConstants.DEFAULT_X_Y;

  // CapForge: rounded corners, border and shadow for every visible component.
  private int cornerRadius = 0;
  private int borderWidth = 0;
  private int borderColor = COLOR_DKGRAY;
  private int elevation = 0;
  private int zIndex = 0;
  private boolean decorationApplied = false;

  /**
   * Creates a new AndroidViewComponent.
   *
   * @param container  container, component will be placed in
   */
  protected AndroidViewComponent(ComponentContainer container) {
    this.container = container;
  }

  /**
   * Returns the {@link View} that is displayed in the UI.
   */
  public abstract View getView();

  /**
   * Returns true iff the `%type%` is visible.
   * @return  true iff the component is visible
   */
  @SimpleProperty(
      description = "Specifies whether the %type% should be visible on the screen. "
          + "Value is true if the %type% is showing and false if hidden.",
      category = PropertyCategory.APPEARANCE)
  public boolean Visible() {
    return getView().getVisibility() == View.VISIBLE;
  }

  /**
   * Specifies whether the `%type%` should be visible on the screen.  Value is `true`{:.logic.block}
   * if the `%type%` is showing and `false`{:.logic.block} if hidden.
   * @param  visibility desired state
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_VISIBILITY,
      defaultValue = "True")
  @SimpleProperty
  public void Visible(boolean visibility) {
    // The principle of least astonishment suggests we not offer the
    // Android option INVISIBLE.
    getView().setVisibility(visibility ? View.VISIBLE : View.GONE);
  }

  /**
   * Returns the horizontal width of the `%type%`, measured in pixels.
   *
   * @return  width in pixels
   */
  @Override
  @SimpleProperty
  public int Width() {
    int zWidth = (int)(getView().getWidth() / container.$form().deviceDensity());
//    System.err.println("AndroidViewComponent: Width() Called, returning " + zWidth);
    return zWidth;
  }

  /**
   * Specifies the horizontal width of the `%type%`, measured in pixels.
   *
   * @param  width in pixels
   */
  @Override
  @SimpleProperty(description = "Specifies the horizontal width of the %type%, measured in pixels.")
  public void Width(int width) {
    container.setChildWidth(this, width);
    lastSetWidth = width;
    if (width <= Component.LENGTH_PERCENT_TAG) {
      container.$form().registerPercentLength(this, width, Form.PercentStorageRecord.Dim.WIDTH);
    } else {
      container.$form().unregisterPercentLength(this, Form.PercentStorageRecord.Dim.WIDTH);
    }
  }

  /**
   * Specifies the horizontal width of the `%type%` as a percentage
   * of the [`Screen`'s `Width`](userinterface.html#Screen.Width).
   *
   * @param pCent width in percent
   */

  @Override
  @SimpleProperty(description = "Specifies the horizontal width of the %type% as a percentage of "
      + "the width of the Screen.")
  public void WidthPercent(int pCent) {
    if (pCent < 0 || pCent > 100) {
      container.$form().dispatchErrorOccurredEvent(this, "WidthPercent",
        ErrorMessages.ERROR_BAD_PERCENT, pCent);
      return;
    }
    int v = -pCent + Component.LENGTH_PERCENT_TAG;
    Width(v);
  }

  /** The last value given to Width, such as -2 (fill parent) or -1050 (50 percent). */
  public int getLastSetWidth() {
    return lastSetWidth;
  }

  /** The last value given to Height. */
  public int getLastSetHeight() {
    return lastSetHeight;
  }

  public void setLastWidth(int width) {
//    System.err.println(this + " percentWidthHolder being set to " + width);
    percentWidthHolder = width;
  }

  public int getSetWidth() {
//    System.err.println(this + " getSetWidth() percentWidthHolder = " + percentWidthHolder);
    if (percentWidthHolder == LENGTH_UNKNOWN) {
      return Width();           // best guess...
    } else {
      return percentWidthHolder;
    }
  }

  public void setLastHeight(int height) {
//    System.err.println(this + " percentHeightHolder being set to " + height);
    percentHeightHolder = height;
  }

  public int getSetHeight() {
//    System.err.println(this + " getSetHeight() percentHeightHolder = " + percentHeightHolder);
    if (percentHeightHolder == LENGTH_UNKNOWN) {
      return Height();           // best guess...
    } else {
      return percentHeightHolder;
    }
  }

  /**
   * Copy the width from another component to this one.  Note that we don't use
   * the getter method to get the property value from the source because the
   * getter returns the computed width whereas we want the width that it was
   * last set to.  That's because we want to preserve values like
   * LENGTH_FILL_PARENT and LENGTH_PREFERRED
   *
   * @param sourceComponent the component to copy from
   */
  @SimplePropertyCopier
  public void CopyWidth(AndroidViewComponent sourceComponent) {
    Width(sourceComponent.lastSetWidth);
  }

  /**
   * Returns the `%type%`'s vertical height, measured in pixels.
   *
   * @return  height in pixels
   */
  @Override
  @SimpleProperty
  public int Height() {
    return (int)(getView().getHeight() / container.$form().deviceDensity());
  }

  /**
   * Specifies the `%type%`'s vertical height, measured in pixels.
   *
   * @param  height in pixels
   */
  @Override
  @SimpleProperty(description = "Specifies the vertical height of the %type%, measured in pixels.")
  public void Height(int height) {
    container.setChildHeight(this, height);
    lastSetHeight = height;
    if (height <= Component.LENGTH_PERCENT_TAG) {
      container.$form().registerPercentLength(this, height, Form.PercentStorageRecord.Dim.HEIGHT);
    } else {
      container.$form().unregisterPercentLength(this, Form.PercentStorageRecord.Dim.HEIGHT);
    }
  }

  /**
   * Specifies the `%type%`'s vertical height as a percentage
   * of the [`Screen`'s `Height`](userinterface.html#Screen.Height).
   *
   * @param pCent height in percent
   */

  @Override
  @SimpleProperty(description = "Specifies the vertical height of the %type% as a percentage of "
      + "the height of the Screen.")
  public void HeightPercent(int pCent) {
    if (pCent < 0 || pCent > 100) {
      container.$form().dispatchErrorOccurredEvent(this, "HeightPercent",
        ErrorMessages.ERROR_BAD_PERCENT, pCent);
      return;
    }
    int v = -pCent + Component.LENGTH_PERCENT_TAG;
    Height(v);
  }

  /**
   * Copy the height from another component to this one.  Note that we don't use
   * the getter method to get the property value from the source because the
   * getter returns the computed width whereas we want the width that it was
   * last set to.  That's because we want to preserve values like
   * LENGTH_FILL_PARENT and LENGTH_PREFERRED
   *
   * @param sourceComponent the component to copy from
   */
  @SimplePropertyCopier
  public void CopyHeight(AndroidViewComponent sourceComponent) {
    Height(sourceComponent.lastSetHeight);
  }

  /**
   * Column property getter method.
   *
   * @return  column property used by the table arrangement
   */
  @SimpleProperty(userVisible = false)
  public int Column() {
    return column;
  }

  /**
   * Column property setter method.
   *
   * @param column  column property used by the table arrangement
   */
  @SimpleProperty(userVisible = false)
  public void Column(int column) {
    this.column = column;
  }

  /**
   * Specifies the position of the Left edge of the component relative to an
   * AbsoluteArrangement.
   *
   * @return the left edge of the view, in pixels
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_INTEGER)
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int Left() {
    return left;
  }

  /**
   * Specifies the position of the Left edge of the component relative to an
   * AbsoluteArrangement.
   *
   * @param x x property used by the absolute arrangement
   */
  @SimpleProperty
  public void Left(int x) {
    this.left = x;
    container.setChildNeedsLayout(this);
  }

  /**
   * Row property getter method.
   *
   * @return  row property used by the table arrangement
   */
  @SimpleProperty(userVisible = false)
  public int Row() {
    return row;
  }

  /**
   * Row property setter method.
   *
   * @param row  row property used by the table arrangement
   */
  @SimpleProperty(userVisible = false)
  public void Row(int row) {
    this.row = row;
  }

  /**
   * Specifies the position of the Top edge of the component relative to an
   * AbsoluteArrangement.
   *
   * @return the top edge of the view, in pixels
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_INTEGER)
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int Top() {
    return top;
  }

  /**
   * Specifies the position of the Top edge of the component relative to an
   * AbsoluteArrangement.
   *
   * @param y y property used by the absolute arrangement
   */
  @SimpleProperty
  public void Top(int y) {
    this.top = y;
    container.setChildNeedsLayout(this);
  }

  /**
   * Returns the radius of the `%type%`'s corners, in pixels.
   */
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Radius of the corners of the %type%, in pixels. 0 means square corners.")
  public int CornerRadius() {
    return cornerRadius;
  }

  /**
   * Specifies the radius of the `%type%`'s corners, in pixels. 0 means square corners.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty
  public void CornerRadius(int radius) {
    cornerRadius = Math.max(0, radius);
    applyDecoration();
  }

  /**
   * Returns the width of the `%type%`'s border, in pixels.
   */
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Width of the border around the %type%, in pixels. 0 means no border.")
  public int BorderWidth() {
    return borderWidth;
  }

  /**
   * Specifies the width of the `%type%`'s border, in pixels. 0 means no border.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty
  public void BorderWidth(int width) {
    borderWidth = Math.max(0, width);
    applyDecoration();
  }

  /**
   * Returns the color of the `%type%`'s border.
   */
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Color of the border around the %type%.")
  public int BorderColor() {
    return borderColor;
  }

  /**
   * Specifies the color of the `%type%`'s border.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_DKGRAY)
  @SimpleProperty
  public void BorderColor(int color) {
    borderColor = color;
    applyDecoration();
  }

  /**
   * Returns the shadow depth of the `%type%`, in pixels.
   */
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Depth of the shadow under the %type%, in pixels. 0 means no shadow.")
  public int Elevation() {
    return elevation;
  }

  /**
   * Specifies the shadow depth of the `%type%`, in pixels. 0 means no shadow.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty
  public void Elevation(int depth) {
    elevation = Math.max(0, depth);
    applyDecoration();
  }

  /**
   * Returns the stacking order of the `%type%`.
   */
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Stacking order of the %type% among the components of the same "
      + "arrangement. A component with a higher ZIndex is drawn on top of one with a lower "
      + "ZIndex where they overlap, as in an AbsoluteArrangement. Components with the same "
      + "ZIndex share a layer and keep their order in the arrangement. Can be negative.")
  public int ZIndex() {
    return zIndex;
  }

  /**
   * Specifies the stacking order of the `%type%`. A higher ZIndex is drawn on top where
   * components overlap; the same ZIndex keeps the order of the arrangement.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_INTEGER,
      defaultValue = "0")
  @SimpleProperty
  public void ZIndex(int z) {
    zIndex = z;
    applyZIndex();
  }

  /**
   * Android draws the children of a layout in order of their Z, so a small
   * translationZ per level puts the view on its layer without a visible shadow.
   */
  protected void applyZIndex() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
      return;
    }
    View view = getView();
    if (view == null) {
      return;
    }
    view.setTranslationZ(zIndex * Z_STEP);
    View parent = view.getParent() instanceof View ? (View) view.getParent() : null;
    if (parent != null) {
      parent.invalidate();
    }
  }

  /** translationZ of one ZIndex level, in pixels: orders views, too small to cast a shadow. */
  private static final float Z_STEP = 0.01f;

  /**
   * Applies CornerRadius, BorderWidth, BorderColor and Elevation to the view.
   * Subclasses that replace their background should call this again afterwards.
   */
  protected void applyDecoration() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
      return;
    }
    View view = getView();
    if (view == null) {
      return;
    }
    if (!decorationApplied && cornerRadius == 0 && borderWidth == 0 && elevation == 0) {
      return;
    }
    decorationApplied = true;
    final float density = view.getResources().getDisplayMetrics().density;
    final float radius = cornerRadius * density;
    if (cornerRadius > 0) {
      view.setOutlineProvider(new ViewOutlineProvider() {
        @Override
        public void getOutline(View v, Outline outline) {
          outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
        }
      });
      view.setClipToOutline(true);
    } else {
      view.setClipToOutline(false);
      view.setOutlineProvider(elevation > 0 ? ViewOutlineProvider.BOUNDS
          : ViewOutlineProvider.BACKGROUND);
    }
    view.setElevation(elevation * density);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      if (borderWidth > 0) {
        GradientDrawable border = new GradientDrawable();
        border.setColor(Color.TRANSPARENT);
        border.setStroke(Math.max(1, Math.round(borderWidth * density)), borderColor);
        border.setCornerRadius(radius);
        view.setForeground(border);
      } else {
        view.setForeground(null);
      }
    }
    view.invalidateOutline();
    view.invalidate();
  }

  /**
   * Returns the corner radius in pixels as set by the user (not scaled).
   */
  protected int getCornerRadius() {
    return cornerRadius;
  }

  // Component implementation

  @Override
  public HandlesEventDispatching getDispatchDelegate() {
    return container.$form();
  }
}
