// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2023 MIT, All rights reserved
// Copyright 2026 the CapForge Studio contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import com.google.appinventor.client.wizards.youngandroid.NewYoungAndroidProjectWizard;
import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.user.client.Command;

/**
 * New project first shows the examples gallery (static/js/ai-examples.js) with a
 * "Blank project" card. That card opens the usual new project dialog. Where the
 * gallery is not on the page, the dialog opens at once.
 */
public class NewProjectAction implements Command {
  @Override
  public void execute() {
    if (!openGallery(LocaleInfo.getCurrentLocale().getLocaleName())) {
      showWizard();
    }
  }

  private static void showWizard() {
    new NewYoungAndroidProjectWizard().show();
    // The wizard will switch to the design view when the new
    // project is created.
  }

  private static native boolean openGallery(String locale) /*-{
    var g = $wnd.CapForgeExamples;
    if (!g || !g.openNew) {
      return false;
    }
    g.openNew(locale, $entry(function() {
      @com.google.appinventor.client.actions.NewProjectAction::showWizard()();
    }));
    return true;
  }-*/;
}
