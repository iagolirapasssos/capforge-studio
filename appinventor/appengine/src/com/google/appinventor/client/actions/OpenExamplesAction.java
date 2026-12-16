// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the CapForge Studio contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.user.client.Command;

/**
 * Opens the examples gallery (static/js/ai-examples.js). Each example becomes a
 * new project in the language of the editor.
 */
public class OpenExamplesAction implements Command {
  @Override
  public void execute() {
    open(LocaleInfo.getCurrentLocale().getLocaleName());
  }

  private static native void open(String locale) /*-{
    if ($wnd.CapForgeExamples) {
      $wnd.CapForgeExamples.open(locale);
    }
  }-*/;
}
