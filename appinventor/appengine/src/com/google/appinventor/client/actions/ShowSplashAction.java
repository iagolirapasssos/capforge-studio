// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import com.google.appinventor.client.TopPanel;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Window;

public class ShowSplashAction implements Command {
  @Override
  public void execute() {
    // CapForge Studio: the welcome page is part of our own help center.
    Window.open("help.html#welcome", TopPanel.WINDOW_OPEN_LOCATION, TopPanel.WINDOW_OPEN_FEATURES);
  }
}
