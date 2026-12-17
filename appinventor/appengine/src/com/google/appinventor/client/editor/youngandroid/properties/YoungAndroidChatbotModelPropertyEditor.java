// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.youngandroid.properties;

import com.google.appinventor.client.widgets.properties.ChoicePropertyEditor;

/**
 * Property editor for the ChatBot Model property. The first choice leaves the
 * model empty, so the app uses the suggested model of the chosen provider.
 */
public class YoungAndroidChatbotModelPropertyEditor extends ChoicePropertyEditor {

  static final String[][] MODELS = {
    {"chatgpt", "gpt-6.3-astra"}, {"chatgpt", "gpt-6-luna"}, {"chatgpt", "gpt-5.6-luna"},
    {"claude", "claude-opus-5-5"}, {"claude", "claude-sonnet-5-5"},
    {"claude", "claude-haiku-5-5"}, {"claude", "claude-fable-5-2"},
    {"gemini", "gemini-3.8-flash"}, {"gemini", "gemini-3.6-flash"},
    {"gemini", "gemini-3.1-pro-preview"}, {"gemini", "gemini-3.5-flash-lite"},
    {"deepseek", "deepseek-flash"}, {"deepseek", "deepseek-v4-pro"}
  };

  private static String label(String provider) {
    for (String[] p : YoungAndroidChatbotProviderPropertyEditor.PROVIDERS) {
      if (p[1].equals(provider)) {
        return p[0];
      }
    }
    return provider;
  }

  private static Choice[] choices() {
    Choice[] values = new Choice[MODELS.length + 1];
    values[0] = new Choice("Default", "");
    for (int i = 0; i < MODELS.length; i++) {
      values[i + 1] = new Choice(label(MODELS[i][0]) + ": " + MODELS[i][1], MODELS[i][1]);
    }
    return values;
  }

  public YoungAndroidChatbotModelPropertyEditor() {
    super(choices());
  }
}
