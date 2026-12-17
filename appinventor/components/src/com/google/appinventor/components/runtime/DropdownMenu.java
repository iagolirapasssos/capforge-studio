// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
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
import com.google.appinventor.components.runtime.util.YailList;

/**
 * A button in the layout that opens a list of choices under it.
 */
@DesignerComponent(version = YaVersion.DROPDOWNMENU_COMPONENT_VERSION,
    description = "<p>A button that is part of the screen and opens a list of choices "
        + "under it when tapped. Set the choices, separated by commas, in "
        + "<code>ItemsFromString</code>. With <code>ShowSelection</code> on, the button shows "
        + "the chosen item. <code>ItemSelected</code> tells which item was chosen. "
        + "Works on Android and iOS.</p>",
    category = ComponentCategory.MENUS,
    iconName = "images/dropdownMenu.svg")
@SimpleObject
public final class DropdownMenu extends AndroidViewComponent {
  private final Context context;
  private final TextView button;
  private final MenuItems items = new MenuItems();
  private String text = "Menu";
  private String selection = "";
  private int selectionIndex = 0;
  private boolean showSelection = true;
  private int backgroundColor = 0xFFEEF2FF;
  private int textColor = 0xFF4F46E5;
  private float fontSize = 14f;
  private boolean enabled = true;

  public DropdownMenu(ComponentContainer container) {
    super(container);
    context = container.$context();
    button = new TextView(context);
    button.setGravity(Gravity.CENTER_VERTICAL);
    button.setSingleLine(true);
    button.setClickable(true);
    button.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        Open();
      }
    });
    container.$add(this);
    render();
  }

  @Override
  public View getView() {
    return button;
  }

  private int dp(float value) {
    return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
        context.getResources().getDisplayMetrics());
  }

  private void render() {
    String label = showSelection && !selection.isEmpty() ? selection : text;
    // A plain triangle shows that the button opens a list.
    button.setText(label + "  \u25BE");
    button.setTextColor(textColor);
    button.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize);
    button.setPadding(dp(14), dp(10), dp(14), dp(10));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(10));
    bg.setColor(backgroundColor);
    bg.setStroke(dp(1), (textColor & 0x00FFFFFF) | 0x44000000);
    button.setBackground(bg);
    button.setEnabled(enabled);
    button.setAlpha(enabled ? 1f : 0.5f);
  }

  @SimpleFunction(description = "Opens the list of choices.")
  public void Open() {
    if (!enabled || items.size() == 0) {
      return;
    }
    final android.widget.PopupMenu popup = new android.widget.PopupMenu(context, button);
    Menu menu = popup.getMenu();
    for (int i = 0; i < items.size(); i++) {
      menu.add(Menu.NONE, i + 1, i + 1, items.get(i));
    }
    popup.setOnMenuItemClickListener(new android.widget.PopupMenu.OnMenuItemClickListener() {
      @Override
      public boolean onMenuItemClick(MenuItem item) {
        selectionIndex = item.getItemId();
        selection = String.valueOf(item.getTitle());
        render();
        ItemSelected(selectionIndex, selection);
        return true;
      }
    });
    popup.show();
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "Menu")
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The text on the button before a choice is made.")
  public void Text(String value) {
    text = value == null ? "" : value;
    render();
  }

  @SimpleProperty
  public String Text() {
    return text;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA,
      defaultValue = "Option 1,Option 2,Option 3")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The choices, separated by commas.")
  public void ItemsFromString(String value) {
    items.fromString(value);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The choices as a list.")
  public YailList Items() {
    return items.toList();
  }

  @SimpleProperty
  public void Items(YailList list) {
    items.fromList(list);
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Shows the chosen item on the button.")
  public void ShowSelection(boolean show) {
    showSelection = show;
    render();
  }

  @SimpleProperty
  public boolean ShowSelection() {
    return showSelection;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The chosen item.")
  public String Selection() {
    return selection;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The chosen item, counting from 1. 0 means none.")
  public int SelectionIndex() {
    return selectionIndex;
  }

  @SimpleProperty
  public void SelectionIndex(int index) {
    if (index >= 1 && index <= items.size()) {
      selectionIndex = index;
      selection = items.get(index - 1);
    } else {
      selectionIndex = 0;
      selection = "";
    }
    render();
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void Enabled(boolean value) {
    enabled = value;
    render();
  }

  @SimpleProperty
  public boolean Enabled() {
    return enabled;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFFEEF2FF")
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
      defaultValue = "&HFF4F46E5")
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

  @SimpleFunction(description = "Adds a choice at the end.")
  public void AddItem(String item) {
    items.add(item);
  }

  @SimpleFunction(description = "Removes the first choice with this text.")
  public void RemoveItem(String item) {
    items.remove(item);
  }

  @SimpleFunction(description = "Removes every choice.")
  public void Clear() {
    items.clear();
    selection = "";
    selectionIndex = 0;
    render();
  }

  @SimpleEvent(description = "A choice was made. The index counts from 1.")
  public void ItemSelected(int index, String item) {
    EventDispatcher.dispatchEvent(this, "ItemSelected", index, item);
  }
}
