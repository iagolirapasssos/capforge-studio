// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.appinventor.client.utils.MessageDialog;

import com.google.gwt.user.client.ui.Image;

/**
 * Mock for the non-visible ImageBot component. ImageBot now calls OpenAI or Google
 * directly with the user's own key, so the mock only explains that once.
 */
public class MockImageBot extends MockNonVisibleComponent {
  public static final String TYPE = "ImageBot";

  private static boolean warningGiven = false;

  public MockImageBot(SimpleEditor editor, String type, Image iconImage) {
    super(editor, type, iconImage);
  }

  @Override
  public void onCreateFromPalette() {
    if (!warningGiven) {
      warningGiven = true;
      MessageDialog.messageDialog(MESSAGES.warningDialogTitle(),
          MESSAGES.imageBotKeyWarning(), MESSAGES.okButton(), null, null);
    }
  }
}
