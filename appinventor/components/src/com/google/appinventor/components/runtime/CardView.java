// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.drawable.GradientDrawable;
import android.view.View;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.ComponentConstants;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;

/**
 * A card: a vertical arrangement with rounded corners, a shadow and an optional border.
 * CornerRadius, Elevation, BorderWidth and BorderColor come from AndroidViewComponent.
 * Place any components inside it, one below another.
 */
@DesignerComponent(version = YaVersion.CARDVIEW_COMPONENT_VERSION,
    description = "A card: a vertical arrangement with rounded corners, a shadow and an "
        + "optional border. Place components inside it, one below another.",
    category = ComponentCategory.LAYOUT,
    iconName = "images/cardView.svg")
@SimpleObject
public class CardView extends HVArrangement {

  // HVArrangement's constructor calls BackgroundColor before these fields are set.
  private GradientDrawable shape;
  private float density = 1;
  private int cardColor = Component.COLOR_WHITE;
  private int padding = 12;

  public CardView(ComponentContainer container) {
    super(container, ComponentConstants.LAYOUT_ORIENTATION_VERTICAL,
        ComponentConstants.NONSCROLLABLE_ARRANGEMENT);
    shape = new GradientDrawable();
    density = container.$context().getResources().getDisplayMetrics().density;
    View v = getView();
    v.setBackground(shape);
    BackgroundColor(Component.COLOR_WHITE);
    CornerRadius(16);
    Elevation(4);
    applyShape();
  }

  private void applyShape() {
    if (shape == null) {
      return;
    }
    View v = getView();
    shape.setColor(cardColor == Component.COLOR_DEFAULT ? Component.COLOR_WHITE : cardColor);
    shape.setCornerRadius(CornerRadius() * density);
    int p = Math.round(padding * density);
    v.setPadding(p, p, p, p);
    v.invalidate();
  }

  /**
   * The color of the card.
   */
  @Override
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty(description = "The color of the card.")
  public void BackgroundColor(int argb) {
    cardColor = argb;
    super.BackgroundColor(argb == Component.COLOR_DEFAULT ? Component.COLOR_WHITE : argb);
    applyShape();
  }

  @Override
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int BackgroundColor() {
    return cardColor;
  }

  /**
   * How round the corners are, in pixels. A card starts at 16.
   */
  @Override
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "16")
  @SimpleProperty
  public void CornerRadius(int radius) {
    super.CornerRadius(radius);
    applyShape();
  }

  /**
   * How high the card floats above the screen. A card starts at 4.
   */
  @Override
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "4")
  @SimpleProperty
  public void Elevation(int depth) {
    super.Elevation(depth);
  }

  /**
   * The color of the border. A card starts with no border color.
   */
  @Override
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_LTGRAY)
  @SimpleProperty
  public void BorderColor(int argb) {
    super.BorderColor(argb);
  }

  /**
   * The space between the edge of the card and its content, in pixels.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "12")
  @SimpleProperty(description = "The space between the edge of the card and its content, "
      + "in pixels.")
  public void Padding(int value) {
    padding = Math.max(0, value);
    applyShape();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int Padding() {
    return padding;
  }
}
