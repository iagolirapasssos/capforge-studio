// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;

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
 * A menu that slides up from the bottom of the screen.
 */
@DesignerComponent(version = YaVersion.BOTTOMSHEETMENU_COMPONENT_VERSION,
    description = "<p>A menu that slides up from the bottom of the screen, with an optional "
        + "title and a cancel row. Call <code>Show</code>. <code>ItemSelected</code> tells which "
        + "item was chosen and <code>Canceled</code> that it closed with no choice. "
        + "Works on Android and iOS (an action sheet there).</p>",
    category = ComponentCategory.MENUS,
    nonVisible = true,
    iconName = "images/bottomSheetMenu.svg")
@SimpleObject
public final class BottomSheetMenu extends AndroidNonvisibleComponent {
  private final MenuItems items = new MenuItems();
  private String title = "";
  private String cancelText = "Cancel";
  private int backgroundColor = Component.COLOR_WHITE;
  private int textColor = Component.COLOR_BLACK;
  private float fontSize = 16f;
  private Dialog dialog;

  public BottomSheetMenu(ComponentContainer container) {
    super(container.$form());
  }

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
   * A title shown above the items. Leave it empty for no title.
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
   * The text of the last row, which closes the menu. Leave it empty for no such row.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "Cancel")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void CancelText(String text) {
    cancelText = text == null ? "" : text;
  }

  @SimpleProperty
  public String CancelText() {
    return cancelText;
  }

  /**
   * The color of the sheet. Used on Android; iOS draws its own action sheet.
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
   * The color of the texts. Used on Android; iOS draws its own action sheet.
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
   * The size of the texts.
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
   * Opens the menu.
   */
  @SimpleFunction
  public void Show() {
    Hide();
    final Dialog d = new Dialog(form);
    d.requestWindowFeature(Window.FEATURE_NO_TITLE);
    final boolean[] chosen = {false};

    LinearLayout sheet = MenuViews.column(form);
    GradientDrawable bg = new GradientDrawable();
    float r = MenuViews.dp(form, 16);
    bg.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
    bg.setColor(backgroundColor);
    sheet.setBackground(bg);
    sheet.setPadding(0, MenuViews.dp(form, 8), 0, MenuViews.dp(form, 8));
    if (!title.isEmpty()) {
      sheet.addView(MenuViews.title(form, title, textColor, fontSize));
    }
    LinearLayout list = MenuViews.column(form);
    MenuViews.OnRow onRow = new MenuViews.OnRow() {
      @Override
      public void onRow(int index, String text) {
        chosen[0] = true;
        d.dismiss();
        ItemSelected(index, text);
      }
    };
    for (int i = 0; i < items.size(); i++) {
      list.addView(MenuViews.row(form, i + 1, items.get(i), textColor, fontSize, onRow));
    }
    final int maxHeight = (int) (form.getResources().getDisplayMetrics().heightPixels * 0.6f);
    ScrollView scroll = new ScrollView(form) {
      @Override
      protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec,
            android.view.View.MeasureSpec.makeMeasureSpec(maxHeight,
                android.view.View.MeasureSpec.AT_MOST));
      }
    };
    scroll.addView(list);
    sheet.addView(scroll, new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    if (!cancelText.isEmpty()) {
      sheet.addView(MenuViews.row(form, 0, cancelText, textColor, fontSize,
          new MenuViews.OnRow() {
            @Override
            public void onRow(int index, String text) {
              d.cancel();
            }
          }));
    }
    d.setContentView(sheet);
    d.setOnDismissListener(new DialogInterface.OnDismissListener() {
      @Override
      public void onDismiss(DialogInterface di) {
        if (dialog == d) {
          dialog = null;
        }
        if (!chosen[0]) {
          Canceled();
        }
      }
    });
    Window w = d.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      w.setGravity(Gravity.BOTTOM);
      w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.WRAP_CONTENT);
      w.setWindowAnimations(android.R.style.Animation_InputMethod);
    }
    dialog = d;
    d.show();
  }

  /**
   * Closes the menu, if it is open, without a choice.
   */
  @SimpleFunction
  public void Hide() {
    if (dialog != null) {
      Dialog d = dialog;
      dialog = null;
      d.cancel();
    }
  }

  /**
   * An item was chosen. The index starts at 1.
   */
  @SimpleEvent
  public void ItemSelected(int index, String item) {
    EventDispatcher.dispatchEvent(this, "ItemSelected", index, item);
  }

  /**
   * The menu closed without a choice.
   */
  @SimpleEvent
  public void Canceled() {
    EventDispatcher.dispatchEvent(this, "Canceled");
  }
}
