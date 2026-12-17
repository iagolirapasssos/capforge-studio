// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.menus.MenuItems;
import com.google.appinventor.components.runtime.menus.MenuViews;
import com.google.appinventor.components.runtime.util.YailList;

/**
 * A side menu (drawer) that slides in from the left or the right of the screen.
 */
@DesignerComponent(version = YaVersion.SIDEMENU_COMPONENT_VERSION,
    description = "<p>A side menu (a drawer) that slides in from the left or the right edge "
        + "of the screen, with a colored header and a list of items. Call <code>Open</code>, "
        + "for example from a menu button, and <code>Close</code>; tapping outside the menu "
        + "also closes it. <code>ItemSelected</code> tells which item was chosen. "
        + "Works on Android and iOS.</p>",
    category = ComponentCategory.MENUS,
    nonVisible = true,
    iconName = "images/sideMenu.svg")
@SimpleObject
public final class SideMenu extends AndroidNonvisibleComponent implements OnPauseListener {
  private static final long DURATION = 220;

  private final MenuItems items = new MenuItems();
  private String title = "";
  private boolean fromRight = false;
  private int widthPercent = 75;
  private int backgroundColor = Component.COLOR_WHITE;
  private int textColor = Component.COLOR_BLACK;
  private int headerColor = 0xFF3F51B5;
  private int headerTextColor = Component.COLOR_WHITE;
  private float fontSize = 16f;

  private FrameLayout overlay;
  private View dim;
  private View panel;
  private boolean open = false;

  public SideMenu(ComponentContainer container) {
    super(container.$form());
    form.registerForOnPause(this);
  }

  @Override
  public void onPause() {
    removeOverlay();
  }

  // Items

  /**
   * The items, separated by commas.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA,
      defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void ItemsFromString(String text) {
    items.fromString(text);
  }

  /**
   * The items of the menu, as a list of texts.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public YailList Items() {
    return items.toList();
  }

  @SimpleProperty
  public void Items(YailList list) {
    items.fromList(list);
  }

  /**
   * The text in the header at the top of the menu. Leave it empty for no header.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void Title(String text) {
    title = text == null ? "" : text;
  }

  @SimpleProperty
  public String Title() {
    return title;
  }

  /**
   * Whether the menu comes from the right edge instead of the left.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "False")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void FromRight(boolean right) {
    fromRight = right;
  }

  @SimpleProperty
  public boolean FromRight() {
    return fromRight;
  }

  /**
   * The width of the menu, as a percent of the screen width (20 to 100).
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "75")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void WidthPercent(int percent) {
    widthPercent = Math.max(20, Math.min(100, percent));
  }

  @SimpleProperty
  public int WidthPercent() {
    return widthPercent;
  }

  /**
   * The color of the menu.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void BackgroundColor(int argb) {
    backgroundColor = argb;
  }

  @SimpleProperty
  public int BackgroundColor() {
    return backgroundColor;
  }

  /**
   * The color of the items' texts.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_BLACK)
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void TextColor(int argb) {
    textColor = argb;
  }

  @SimpleProperty
  public int TextColor() {
    return textColor;
  }

  /**
   * The color of the header.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFF3F51B5")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void HeaderColor(int argb) {
    headerColor = argb;
  }

  @SimpleProperty
  public int HeaderColor() {
    return headerColor;
  }

  /**
   * The color of the header's text.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void HeaderTextColor(int argb) {
    headerTextColor = argb;
  }

  @SimpleProperty
  public int HeaderTextColor() {
    return headerTextColor;
  }

  /**
   * The size of the items' texts.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_FLOAT,
      defaultValue = "16.0")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void FontSize(float size) {
    fontSize = size > 0 ? size : 16f;
  }

  @SimpleProperty
  public float FontSize() {
    return fontSize;
  }

  /**
   * Whether the menu is open.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean IsOpen() {
    return open;
  }

  /**
   * Adds an item at the end of the menu.
   */
  @SimpleFunction
  public void AddItem(String item) {
    items.add(item);
  }

  /**
   * Removes the item with this text.
   */
  @SimpleFunction
  public void RemoveItem(String item) {
    items.remove(item);
  }

  /**
   * Removes all items.
   */
  @SimpleFunction
  public void Clear() {
    items.clear();
  }

  /**
   * Slides the menu in.
   */
  @SimpleFunction
  public void Open() {
    if (open) {
      return;
    }
    ViewGroup root = (ViewGroup) form.findViewById(android.R.id.content);
    if (root == null) {
      return;
    }
    removeOverlay();
    overlay = new FrameLayout(form);
    overlay.setClickable(true);
    dim = new View(form);
    dim.setBackgroundColor(Color.argb(110, 0, 0, 0));
    dim.setAlpha(0f);
    dim.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        Close();
      }
    });
    overlay.addView(dim, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    LinearLayout column = MenuViews.column(form);
    column.setBackgroundColor(backgroundColor);
    column.setClickable(true);
    if (!title.isEmpty()) {
      TextView header = MenuViews.title(form, title, headerTextColor, fontSize + 4);
      header.setBackgroundColor(headerColor);
      int pad = MenuViews.dp(form, 20);
      header.setPadding(pad, MenuViews.dp(form, 32), pad, pad);
      column.addView(header, new LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    LinearLayout list = MenuViews.column(form);
    list.setPadding(0, MenuViews.dp(form, 8), 0, MenuViews.dp(form, 8));
    MenuViews.OnRow onRow = new MenuViews.OnRow() {
      @Override
      public void onRow(int index, String text) {
        Close();
        ItemSelected(index, text);
      }
    };
    for (int i = 0; i < items.size(); i++) {
      list.addView(MenuViews.row(form, i + 1, items.get(i), textColor, fontSize, onRow));
    }
    ScrollView scroll = new ScrollView(form);
    scroll.addView(list);
    column.addView(scroll, new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    column.setElevation(MenuViews.dp(form, 16));

    int width = root.getWidth() > 0 ? root.getWidth()
        : form.getResources().getDisplayMetrics().widthPixels;
    final int panelWidth = width * widthPercent / 100;
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(panelWidth,
        ViewGroup.LayoutParams.MATCH_PARENT, fromRight ? Gravity.END : Gravity.START);
    panel = column;
    overlay.addView(panel, lp);
    root.addView(overlay, new ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    overlay.bringToFront();
    overlay.setTranslationZ(MenuViews.dp(form, 24));

    panel.setTranslationX(fromRight ? panelWidth : -panelWidth);
    panel.animate().translationX(0).setDuration(DURATION).start();
    dim.animate().alpha(1f).setDuration(DURATION).start();
    open = true;
    Opened();
  }

  /**
   * Slides the menu out.
   */
  @SimpleFunction
  public void Close() {
    if (!open) {
      return;
    }
    open = false;
    final FrameLayout closing = overlay;
    if (panel != null && dim != null) {
      int w = panel.getWidth();
      panel.animate().translationX(fromRight ? w : -w).setDuration(DURATION).start();
      dim.animate().alpha(0f).setDuration(DURATION).withEndAction(new Runnable() {
        @Override
        public void run() {
          if (overlay == closing) {
            removeOverlay();
          }
        }
      }).start();
    } else {
      removeOverlay();
    }
    Closed();
  }

  /**
   * Opens the menu if it is closed, and closes it if it is open.
   */
  @SimpleFunction
  public void Toggle() {
    if (open) {
      Close();
    } else {
      Open();
    }
  }

  private void removeOverlay() {
    if (overlay != null && overlay.getParent() instanceof ViewGroup) {
      ((ViewGroup) overlay.getParent()).removeView(overlay);
    }
    overlay = null;
    panel = null;
    dim = null;
    if (open) {
      open = false;
      Closed();
    }
  }

  /**
   * An item was chosen. The index starts at 1. The menu closes first.
   */
  @SimpleEvent
  public void ItemSelected(int index, String item) {
    EventDispatcher.dispatchEvent(this, "ItemSelected", index, item);
  }

  /**
   * The menu opened.
   */
  @SimpleEvent
  public void Opened() {
    EventDispatcher.dispatchEvent(this, "Opened");
  }

  /**
   * The menu closed.
   */
  @SimpleEvent
  public void Closed() {
    EventDispatcher.dispatchEvent(this, "Closed");
  }
}
