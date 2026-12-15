// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023-2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.wizards;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.InputElement;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.FocusEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.ListBox;

import java.util.logging.Logger;

public class UISettingsWizard {

  interface UISettingsWizardUiBinder extends UiBinder<Dialog, UISettingsWizard> {}

  private static final Logger LOG = Logger.getLogger(UISettingsWizard.class.getName());

  // UI element for project name
  @UiField protected Dialog uiDialog;
  @UiField protected Button applyButton;
  @UiField protected Button cancelButton;
  @UiField protected Button topInvisible;
  @UiField protected Button bottomInvisible;
  @UiField protected InputElement lightRadioButton;
  @UiField protected InputElement darkRadioButton;
  boolean firstUIChoice = false;
  private HandlerRegistration resizeHandler;

  /**
   * Creates a new YoungAndroid project wizard.
   */
  public UISettingsWizard() {
    this(false);
  }

  public UISettingsWizard(boolean intro) {
    bindUI();
    firstUIChoice = intro;
    // CapForge Studio has one look, Modern, in light or dark.
    if (Ode.getUserDarkThemeEnabled()) {
      darkRadioButton.setChecked(true);
    } else {
      lightRadioButton.setChecked(true);
    }
    cancelButton.setVisible(!intro);
    show();
  }

  public void bindUI() {
    UISettingsWizardUiBinder uibinder = GWT.create(UISettingsWizardUiBinder.class);
    uibinder.createAndBindUi(this);
    resizeHandler = Window.addResizeHandler(event -> {
      if (uiDialog.isShowing()) {
        uiDialog.center();
      }
    });
  }

  public void show() {
    uiDialog.center();
    lightRadioButton.focus();
  }

  public void hide() {
    uiDialog.hide();
    resizeHandler.removeHandler();
  }

  @UiHandler("cancelButton")
  protected void cancelAdd(ClickEvent e) {
    hide();
  }

  @UiHandler("applyButton")
  protected void applySettings(ClickEvent e) {

    if (firstUIChoice) {
      Ode.setShowUIPicker(false);
    }
    Ode.setUserNewLayout(true);
    Ode.setUserModernTheme(true);
    Ode.setUserDarkThemeEnabled(darkRadioButton.isChecked());
    Ode.saveUserDesignSettings();
    hide();
  }

  @UiHandler("topInvisible")
  protected void FocusLast(FocusEvent event) {
     applyButton.setFocus(true);
  }

  @UiHandler("bottomInvisible")
  protected void FocusFirst(FocusEvent event) {
     lightRadioButton.focus();
  }

}
