// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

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
import com.google.appinventor.components.runtime.util.YailList;

/**
 * A small menu that opens next to a component.
 */
@DesignerComponent(version = YaVersion.POPUPMENU_COMPONENT_VERSION,
    description = "<p>A small menu that opens next to a component, for example from a button's "
        + "<code>Click</code> or <code>LongClick</code> event, which makes it a context menu. "
        + "Call <code>Show</code> with the component. <code>ItemSelected</code> tells which "
        + "item was chosen and <code>Dismissed</code> that it closed with no choice. "
        + "Works on Android and iOS.</p>",
    category = ComponentCategory.MENUS,
    nonVisible = true,
    iconName = "images/popupMenu.svg")
@SimpleObject
public final class PopupMenu extends AndroidNonvisibleComponent {
  private final MenuItems items = new MenuItems();
  private String title = "";

  public PopupMenu(ComponentContainer container) {
    super(container.$form());
  }

  /**
   * The items, separated by commas, for example: Edit, Copy, Delete.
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
   * Opens the menu next to the component.
   */
  @SimpleFunction
  public void Show(final AndroidViewComponent component) {
    View anchor = component == null ? null : component.getView();
    if (anchor == null || items.size() == 0) {
      return;
    }
    final android.widget.PopupMenu popup = new android.widget.PopupMenu(form, anchor);
    Menu menu = popup.getMenu();
    if (!title.isEmpty()) {
      menu.add(Menu.NONE, 0, 0, title).setEnabled(false);
    }
    for (int i = 0; i < items.size(); i++) {
      menu.add(Menu.NONE, i + 1, i + 1, items.get(i));
    }
    final boolean[] chosen = {false};
    popup.setOnMenuItemClickListener(new android.widget.PopupMenu.OnMenuItemClickListener() {
      @Override
      public boolean onMenuItemClick(MenuItem item) {
        if (item.getItemId() < 1) {
          return false;
        }
        chosen[0] = true;
        ItemSelected(item.getItemId(), String.valueOf(item.getTitle()));
        return true;
      }
    });
    popup.setOnDismissListener(new android.widget.PopupMenu.OnDismissListener() {
      @Override
      public void onDismiss(android.widget.PopupMenu menu) {
        if (!chosen[0]) {
          Dismissed();
        }
      }
    });
    popup.show();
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
  public void Dismissed() {
    EventDispatcher.dispatchEvent(this, "Dismissed");
  }
}
