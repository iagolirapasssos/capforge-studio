// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.youngandroid.properties;

import com.google.appinventor.client.widgets.properties.ChoicePropertyEditor;

/**
 * Property editor for the ChatBot Provider property. CapForge Studio calls each
 * provider directly with the app's own key, so the choices are fixed here
 * instead of being fetched from a proxy server.
 */
public class YoungAndroidChatbotProviderPropertyEditor extends ChoicePropertyEditor {

  static final String[][] PROVIDERS = {
    {"ChatGPT", "chatgpt"},
    {"Claude", "claude"},
    {"Gemini", "gemini"},
    {"DeepSeek", "deepseek"}
  };

  private static Choice[] choices() {
    Choice[] values = new Choice[PROVIDERS.length];
    for (int i = 0; i < PROVIDERS.length; i++) {
      values[i] = new Choice(PROVIDERS[i][0], PROVIDERS[i][1]);
    }
    return values;
  }

  public YoungAndroidChatbotProviderPropertyEditor() {
    super(choices());
  }
}
