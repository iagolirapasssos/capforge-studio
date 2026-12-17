// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.IsColor;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.menus.MenuItems;
import com.google.appinventor.components.runtime.util.MediaUtil;
import com.google.appinventor.components.runtime.util.YailList;

import java.io.IOException;

/**
 * A menu that sits in the screen layout: a toolbar, tabs, a bottom navigation
 * bar or a row of chips.
 */
@DesignerComponent(version = YaVersion.MENUBAR_COMPONENT_VERSION,
    description = "<p>A menu that is part of the screen, so you place it in the Designer like "
        + "a button. <code>Style</code> picks how it looks: <code>Toolbar</code> (a row of "
        + "text buttons), <code>Tabs</code> (with a line under the chosen item), "
        + "<code>BottomNavigation</code> (items that share the width, with an optional "
        + "picture over each text) or <code>Chips</code> (rounded buttons). Set the items, "
        + "separated by commas, in <code>ItemsFromString</code>, and optional pictures in "
        + "<code>Images</code>. <code>ItemSelected</code> tells which item was tapped. "
        + "Works on Android and iOS.</p>",
    category = ComponentCategory.MENUS,
    iconName = "images/menuBar.svg")
@SimpleObject
public final class MenuBar extends AndroidViewComponent {
  private final Context context;
  private final FrameLayout frame;
  private final MenuItems items = new MenuItems();
  private final MenuItems images = new MenuItems();
  private String style = "Tabs";
  private int selectedIndex = 1;
  private int backgroundColor = Component.COLOR_WHITE;
  private int textColor = 0xFF475569;
  private int selectedColor = 0xFF4F46E5;
  private float fontSize = 14f;

  public MenuBar(ComponentContainer container) {
    super(container);
    context = container.$context();
    frame = new FrameLayout(context);
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    render();
  }

  @Override
  public View getView() {
    return frame;
  }

  private int dp(float value) {
    return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
        context.getResources().getDisplayMetrics());
  }

  private void render() {
    frame.removeAllViews();
    frame.setBackgroundColor(backgroundColor);
    boolean bottom = "BottomNavigation".equals(style);
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    int pad = "Chips".equals(style) ? dp(8) : dp(4);
    row.setPadding(pad, pad, pad, pad);
    for (int i = 0; i < items.size(); i++) {
      View item = itemView(i);
      LinearLayout.LayoutParams lp = bottom
          ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
          : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
              ViewGroup.LayoutParams.WRAP_CONTENT);
      if ("Chips".equals(style)) {
        lp.setMargins(dp(4), 0, dp(4), 0);
      }
      row.addView(item, lp);
    }
    if (bottom) {
      frame.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.WRAP_CONTENT));
    } else {
      HorizontalScrollView scroll = new HorizontalScrollView(context);
      scroll.setHorizontalScrollBarEnabled(false);
      scroll.addView(row);
      frame.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.WRAP_CONTENT));
    }
  }

  private View itemView(final int index) {
    final boolean selected = index + 1 == selectedIndex;
    int color = selected ? selectedColor : textColor;
    LinearLayout box = new LinearLayout(context);
    box.setOrientation("BottomNavigation".equals(style) ? LinearLayout.VERTICAL
        : LinearLayout.HORIZONTAL);
    box.setGravity(Gravity.CENTER);
    box.setPadding(dp(14), dp(10), dp(14), dp(10));
    box.setClickable(true);
    box.setContentDescription(items.get(index));
    if (index < images.size()) {
      try {
        BitmapDrawable drawable = MediaUtil.getBitmapDrawable(container.$form(), images.get(index));
        if (drawable != null) {
          ImageView icon = new ImageView(context);
          icon.setImageDrawable(drawable);
          icon.setColorFilter(color);
          LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(24), dp(24));
          if (!"BottomNavigation".equals(style)) {
            ilp.setMargins(0, 0, dp(6), 0);
          }
          box.addView(icon, ilp);
        }
      } catch (IOException e) {
        // A missing picture leaves the text alone.
      }
    }
    TextView text = new TextView(context);
    text.setText(items.get(index));
    text.setTextColor(color);
    text.setTextSize(TypedValue.COMPLEX_UNIT_SP,
        "BottomNavigation".equals(style) ? fontSize - 2 : fontSize);
    text.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
    text.setSingleLine(true);
    box.addView(text);
    if ("Tabs".equals(style) && selected) {
      box.setBackground(new UnderlineDrawable(selectedColor, dp(3)));
    } else if ("Chips".equals(style)) {
      GradientDrawable chip = new GradientDrawable();
      chip.setCornerRadius(dp(18));
      chip.setColor(selected ? (selectedColor & 0x00FFFFFF) | 0x26000000 : 0x00000000);
      chip.setStroke(dp(1), selected ? selectedColor : (textColor & 0x00FFFFFF) | 0x55000000);
      box.setBackground(chip);
      box.setPadding(dp(14), dp(6), dp(14), dp(6));
    }
    box.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        selectedIndex = index + 1;
        render();
        ItemSelected(index + 1, items.get(index));
      }
    });
    return box;
  }

  /** A line at the bottom edge, used to mark the chosen tab. */
  private static final class UnderlineDrawable extends android.graphics.drawable.Drawable {
    private final android.graphics.Paint paint = new android.graphics.Paint();
    private final int height;

    UnderlineDrawable(int color, int height) {
      paint.setColor(color);
      this.height = height;
    }

    @Override
    public void draw(android.graphics.Canvas canvas) {
      android.graphics.Rect b = getBounds();
      canvas.drawRect(b.left, b.bottom - height, b.right, b.bottom, paint);
    }

    @Override
    public void setAlpha(int alpha) {
      paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(android.graphics.ColorFilter filter) {
      paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
      return android.graphics.PixelFormat.TRANSLUCENT;
    }
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Tabs",
      editorArgs = {"Toolbar", "Tabs", "BottomNavigation", "Chips"})
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "How the menu looks: Toolbar, Tabs, BottomNavigation or Chips.")
  public void Style(String value) {
    if ("Toolbar".equals(value) || "Tabs".equals(value) || "BottomNavigation".equals(value)
        || "Chips".equals(value)) {
      style = value;
      render();
    }
  }

  @SimpleProperty
  public String Style() {
    return style;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA,
      defaultValue = "Home,Search,Profile")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The items, separated by commas.")
  public void ItemsFromString(String text) {
    items.fromString(text);
    render();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The items as a list.")
  public YailList Items() {
    return items.toList();
  }

  @SimpleProperty
  public void Items(YailList list) {
    items.fromList(list);
    render();
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Optional picture file names, separated by commas, one for each item "
          + "in the same order. The pictures take the item color.")
  public void Images(String text) {
    images.fromString(text);
    render();
  }

  @SimpleProperty
  public String Images() {
    StringBuilder b = new StringBuilder();
    for (String s : images.all()) {
      if (b.length() > 0) {
        b.append(',');
      }
      b.append(s);
    }
    return b.toString();
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "1")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The chosen item, counting from 1. 0 means none.")
  public void SelectionIndex(int index) {
    selectedIndex = index;
    render();
  }

  @SimpleProperty
  public int SelectionIndex() {
    return selectedIndex;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The chosen item.")
  public String Selection() {
    return selectedIndex >= 1 && selectedIndex <= items.size() ? items.get(selectedIndex - 1) : "";
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void BackgroundColor(int argb) {
    backgroundColor = argb;
    render();
  }

  @SimpleProperty
  @IsColor
  public int BackgroundColor() {
    return backgroundColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFF475569")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void TextColor(int argb) {
    textColor = argb;
    render();
  }

  @SimpleProperty
  @IsColor
  public int TextColor() {
    return textColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFF4F46E5")
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The color of the chosen item.")
  public void SelectedColor(int argb) {
    selectedColor = argb;
    render();
  }

  @SimpleProperty
  @IsColor
  public int SelectedColor() {
    return selectedColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_FLOAT,
      defaultValue = "14.0")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void FontSize(float size) {
    fontSize = size > 0 ? size : 14f;
    render();
  }

  @SimpleProperty
  public float FontSize() {
    return fontSize;
  }

  @SimpleFunction(description = "Adds an item at the end.")
  public void AddItem(String item) {
    items.add(item);
    render();
  }

  @SimpleFunction(description = "Removes the first item with this text.")
  public void RemoveItem(String item) {
    items.remove(item);
    render();
  }

  @SimpleFunction(description = "Removes every item.")
  public void Clear() {
    items.clear();
    render();
  }

  @SimpleEvent(description = "An item was tapped. The index counts from 1.")
  public void ItemSelected(int index, String item) {
    EventDispatcher.dispatchEvent(this, "ItemSelected", index, item);
  }
}
