// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.editor.blocks.BlocklyPanel;
import com.google.appinventor.client.widgets.DialogBox;
import com.google.appinventor.common.version.GitBuildId;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.SimplePanel;

public class AboutAction implements Command {
  @Override
  public void execute() {
    final DialogBox db = new DialogBox(false, true);
    db.setText(MESSAGES.aboutDialogTitle());
    db.setStyleName("ode-DialogBox");
    db.setWidth("420px");
    db.setGlassEnabled(true);
    db.setAnimationEnabled(true);

    FlowPanel contents = new FlowPanel();
    contents.setStyleName("ode-VerticalLayout");
    String html = "<div style=\"display:flex;gap:14px;align-items:center;margin-bottom:12px\">"
        + "<img src=\"static/images/capforge-icon.svg\" width=\"56\" height=\"56\" alt=\"\">"
        + "<div><div style=\"font-size:20px;font-weight:600\">CapForge Studio</div>"
        + "<div style=\"opacity:.75\">"
        + SafeHtmlUtils.htmlEscape(MESSAGES.gitBuildId(GitBuildId.getDate(), GitBuildId.getVersion()))
        + "</div></div></div>"
        + "<p>" + SafeHtmlUtils.htmlEscape(MESSAGES.aboutDialogBody()) + "</p>"
        + "<p>Companion: " + SafeHtmlUtils.htmlEscape(BlocklyPanel.getCompVersion()) + "</p>"
        + "<p><a href=\"help.html\" target=\"_blank\" rel=\"noopener\">"
        + SafeHtmlUtils.htmlEscape(MESSAGES.aboutDialogHelp()) + "</a></p>"
        + "<p style=\"opacity:.7;font-size:12px\">"
        + SafeHtmlUtils.htmlEscape(MESSAGES.aboutDialogCredits()) + "</p>";
    HTML message = new HTML(html);

    SimplePanel holder = new SimplePanel();
    Button ok = new Button(MESSAGES.aboutDialogClose());
    ok.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        db.hide();
      }
    });
    holder.add(ok);
    contents.add(message);
    contents.add(holder);
    db.setWidget(contents);
    db.center();
    db.show();
  }
}
