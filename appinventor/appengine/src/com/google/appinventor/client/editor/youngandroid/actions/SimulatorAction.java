// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.youngandroid.actions;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.editor.FileEditor;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.http.client.URL;
import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.user.client.Command;

/**
 * Opens the web simulator (simulator.html) for the current project and screen.
 * The tab is opened right away, so that the browser does not block it, and it
 * is pointed at the simulator once every open editor has been saved.
 */
public class SimulatorAction implements Command {
  private boolean newTab = false;

  /** When true, the simulator opens in a new tab instead of the floating window. */
  public void setNewTab(boolean newTab) {
    this.newTab = newTab;
  }

  @Override
  public void execute() {
    final Ode ode = Ode.getInstance();
    long projectId = ode.getCurrentYoungAndroidProjectId();
    if (projectId == 0) {
      return;
    }
    String screen = "Screen1";
    FileEditor editor = ode.getCurrentFileEditor();
    if (editor != null) {
      String fileId = editor.getFileId();
      int slash = fileId.lastIndexOf('/');
      int dot = fileId.lastIndexOf('.');
      if (dot > slash) {
        screen = fileId.substring(slash + 1, dot);
      }
    }
    final String url = "simulator.html?project=" + projectId
        + "&screen=" + URL.encodeQueryString(screen)
        + "&locale=" + URL.encodeQueryString(LocaleInfo.getCurrentLocale().getLocaleName());
    if (!newTab && hasFloat()) {
      ode.getEditorManager().saveDirtyEditors(new Command() {
        @Override
        public void execute() {
          openFloat(url);
        }
      });
      return;
    }
    final JavaScriptObject tab = openBlank();
    ode.getEditorManager().saveDirtyEditors(new Command() {
      @Override
      public void execute() {
        navigateWhenStored(tab, url);
      }
    });
  }

  private static native boolean hasFloat()/*-{
    return !!$wnd.CapForgeSimFloat;
  }-*/;

  private static native void openFloat(String url)/*-{
    $wnd.CapForgeSimFloat.open(url);
  }-*/;

  private static native JavaScriptObject openBlank()/*-{
    return $wnd.open('', '_blank');
  }-*/;

  private static native void navigateWhenStored(JavaScriptObject tab, String url)/*-{
    var go = function() {
      if (tab && !tab.closed) {
        tab.location.href = url;
      } else {
        $wnd.open(url, '_blank');
      }
    };
    if ($wnd.AILocal && $wnd.AILocal.whenSaved) {
      $wnd.AILocal.whenSaved().then(go, go);
    } else {
      go();
    }
  }-*/;
}
