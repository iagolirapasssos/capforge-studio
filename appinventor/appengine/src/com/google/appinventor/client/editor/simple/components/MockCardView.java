// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.appinventor.components.common.ComponentConstants;

/**
 * Designer stand-in for CardView: a vertical arrangement. The rounded corners, the
 * shadow and the border are drawn by MockVisibleComponent from CornerRadius,
 * Elevation, BorderWidth and BorderColor.
 */
public final class MockCardView extends MockHVArrangement {
  public static final String TYPE = "CardView";

  public MockCardView(SimpleEditor editor) {
    super(editor, TYPE, images.vertical(), ComponentConstants.LAYOUT_ORIENTATION_VERTICAL,
        ComponentConstants.NONSCROLLABLE_ARRANGEMENT);
  }
}
