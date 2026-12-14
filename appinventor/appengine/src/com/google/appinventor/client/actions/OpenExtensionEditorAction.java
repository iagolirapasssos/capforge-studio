// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import com.google.gwt.http.client.URL;
import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Window;

/**
 * Opens the extension editor (extensions.html) in a new tab, in the language of
 * the editor. It writes extensions for Android (Java) and iOS (Swift) and builds
 * them into an .aix with CapForge.
 */
public class OpenExtensionEditorAction implements Command {
  @Override
  public void execute() {
    String locale = LocaleInfo.getCurrentLocale().getLocaleName();
    Window.open("extensions.html?locale=" + URL.encodeQueryString(locale), "_blank", "");
  }
}
