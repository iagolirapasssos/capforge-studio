// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.gwt.user.client.ui.Image;

/**
 * Mock TileMap. It is not drawn by itself: the Canvas it names draws its tiles,
 * so every change here repaints the canvases of the screen.
 */
public final class MockTileMap extends MockNonVisibleComponent {

  public static final String TYPE = "TileMap";

  public MockTileMap(SimpleEditor editor, String type, Image iconImage) {
    super(editor, type, iconImage);
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    MockCanvas.refreshAllTiles(editor);
  }

  @Override
  public void onRemoved() {
    super.onRemoved();
    MockCanvas.refreshAllTiles(editor);
  }
}
