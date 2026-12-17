// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.view.Menu;
import android.view.MenuItem;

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
 * Adds items to the menu of the screen's title bar.
 */
@DesignerComponent(version = YaVersion.OPTIONSMENU_COMPONENT_VERSION,
    description = "<p>Adds items to the menu of the screen's title bar: the three dots menu on "
        + "Android and a menu button at the top right on iOS. The first "
        + "<code>ActionCount</code> items also show as buttons in the title bar when there is "
        + "room. The title bar must be visible (<code>TitleVisible</code> on the Screen).</p>"
        + "<p>Set the items in <code>ItemsFromString</code> (separated by commas) or with "
        + "<code>Items</code>. <code>ItemSelected</code> tells which item was chosen. "
        + "Works on Android and iOS.</p>",
    category = ComponentCategory.MENUS,
    nonVisible = true,
    iconName = "images/optionsMenu.svg")
@SimpleObject
public final class OptionsMenu extends AndroidNonvisibleComponent
    implements OnCreateOptionsMenuListener, OnOptionsItemSelectedListener {
  private static int nextGroup = 0x4300;

  private final int group;
  private final MenuItems items = new MenuItems();
  private int actionCount = 0;
  private boolean visible = true;

  public OptionsMenu(ComponentContainer container) {
    super(container.$form());
    synchronized (OptionsMenu.class) {
      group = nextGroup++;
    }
    form.registerForOnCreateOptionsMenu(this);
    form.registerForOnOptionsItemSelected(this);
  }

  private void refresh() {
    form.invalidateOptionsMenu();
  }

  @Override
  public void onCreateOptionsMenu(Menu menu) {
    menu.removeGroup(group);
    for (int i = 0; i < items.size(); i++) {
      MenuItem item = menu.add(group, i + 1, 10 + i, items.get(i));
      item.setShowAsAction(i < actionCount
          ? MenuItem.SHOW_AS_ACTION_IF_ROOM : MenuItem.SHOW_AS_ACTION_NEVER);
    }
    menu.setGroupVisible(group, visible);
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    if (item.getGroupId() != group) {
      return false;
    }
    int index = item.getItemId();
    ItemSelected(index, String.valueOf(item.getTitle()));
    return true;
  }

  /**
   * The items, separated by commas, for example: Share, Settings, Help.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA,
      defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public void ItemsFromString(String text) {
    items.fromString(text);
    refresh();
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
    refresh();
  }

  /**
   * How many of the first items also show as buttons in the title bar, when there is room.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void ActionCount(int count) {
    actionCount = Math.max(0, count);
    refresh();
  }

  @SimpleProperty
  public int ActionCount() {
    return actionCount;
  }

  /**
   * Whether the items show in the menu.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public void Visible(boolean show) {
    visible = show;
    refresh();
  }

  @SimpleProperty
  public boolean Visible() {
    return visible;
  }

  /**
   * Adds an item at the end of the menu.
   */
  @SimpleFunction
  public void AddItem(String item) {
    items.add(item);
    refresh();
  }

  /**
   * Removes the item with this text.
   */
  @SimpleFunction
  public void RemoveItem(String item) {
    if (items.remove(item)) {
      refresh();
    }
  }

  /**
   * Removes all items.
   */
  @SimpleFunction
  public void Clear() {
    items.clear();
    refresh();
  }

  /**
   * An item was chosen. The index starts at 1.
   */
  @SimpleEvent
  public void ItemSelected(int index, String item) {
    EventDispatcher.dispatchEvent(this, "ItemSelected", index, item);
  }
}
