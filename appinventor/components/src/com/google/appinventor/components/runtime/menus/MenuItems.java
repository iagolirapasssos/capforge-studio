// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.menus;

import com.google.appinventor.components.runtime.util.ElementsUtil;
import com.google.appinventor.components.runtime.util.YailList;

import java.util.ArrayList;
import java.util.List;

/**
 * The text items of a menu, shared by the components in the Menus category.
 */
public final class MenuItems {
  private final List<String> items = new ArrayList<>();

  public void fromString(String text) {
    items.clear();
    if (text == null) {
      return;
    }
    for (String part : text.split(",")) {
      String item = part.trim();
      if (!item.isEmpty()) {
        items.add(item);
      }
    }
  }

  public void fromList(YailList list) {
    items.clear();
    for (String o : list.toStringArray()) {
      String item = o.trim();
      if (!item.isEmpty()) {
        items.add(item);
      }
    }
  }

  public YailList toList() {
    return ElementsUtil.makeYailListFromList(new ArrayList<>(items));
  }

  public void add(String item) {
    if (item != null && !item.trim().isEmpty()) {
      items.add(item.trim());
    }
  }

  public boolean remove(String item) {
    return items.remove(item);
  }

  public void clear() {
    items.clear();
  }

  public int size() {
    return items.size();
  }

  public String get(int index) {
    return items.get(index);
  }

  public List<String> all() {
    return items;
  }
}
