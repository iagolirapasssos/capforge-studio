// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.appinventor.shared.rpc.user.Config;
import com.google.appinventor.shared.rpc.user.SplashConfig;
import com.google.appinventor.shared.rpc.user.User;
import com.google.appinventor.shared.rpc.user.UserInfoServiceAsync;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import java.util.ArrayList;

/**
 * User service that keeps settings, the backpack and user files (such as the
 * Android keystore) in the browser.
 */
public class LocalUserInfoService implements UserInfoServiceAsync {
  private static final String SETTINGS_KEY = "user:settings";
  private static final String BACKPACK_KEY = "user:backpack";
  private static final String SHARED_BACKPACK_PREFIX = "backpack:";
  static final String USER_FILE_PREFIX = "userfile:";

  private static final String DEFAULT_SETTINGS = "{\"GeneralSettings\":{\"LastLocale\":\"en\","
      + "\"Folders\":\"\",\"AutoloadLastProject\":\"true\",\"ShowUIPicker\":\"false\","
      + "\"NewLayout\":\"true\"}}";

  private static <T> void later(final AsyncCallback<T> callback, final T value) {
    if (callback != null) {
      Scheduler.get().scheduleDeferred(() -> callback.onSuccess(value));
    }
  }

  @Override
  public void getSystemConfig(String sessionId, final AsyncCallback<Config> callback) {
    // Wait for the browser storage to load before the editor asks for projects.
    LocalStore.await(LocalStore.ready(), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject result) {
        callback.onSuccess(makeConfig());
      }

      @Override
      public void onFailure(Throwable caught) {
        LocalStore.log("Browser storage is not available: " + caught.getMessage());
        callback.onSuccess(makeConfig());
      }
    });
  }

  private static Config makeConfig() {
    Config config = new Config();
    User user = new User("local", LocalProjectService.LOCAL_USER_EMAIL, true, false, "local");
    user.setReadOnly(false);
    config.setUser(user);
    config.setSplashConfig(new SplashConfig(0, 0, 0, ""));
    config.setLibraryUrl("http://appinventor.mit.edu/explore/library");
    config.setGetStartedUrl("http://appinventor.mit.edu/explore/get-started");
    config.setTutorialsUrl("http://appinventor.mit.edu/explore/ai2/tutorials");
    config.setExtensionsUrl("http://appinventor.mit.edu/extensions");
    config.setTroubleshootingUrl("http://appinventor.mit.edu/explore/ai2/support/troubleshooting");
    config.setForumsUrl("https://community.appinventor.mit.edu");
    config.setFeedbackUrl("https://github.com/iagolirapasssos/appinventor-sources/issues");
    config.setReleaseNotesUrl("http://appinventor.mit.edu/ai2/ReleaseNotes.html");
    config.setTosUrl("");
    config.setReferenceComponentsUrl("reference/components/");
    config.setNoop(0);
    config.setGalleryEnabled(false);
    config.setDeleteAccountAllowed(true);
    config.setIosExtensions("[]");
    // iOS (IPA) builds run on a GitHub macOS runner through CapForge.
    config.setiOSBuildServer(true);
    config.setTutorialUrlAllowed(new ArrayList<String>());
    return config;
  }

  @Override
  public void getUserBackpack(AsyncCallback<String> callback) {
    String backpack = LocalStore.kvGetString(BACKPACK_KEY);
    later(callback, backpack == null ? "[]" : backpack);
  }

  @Override
  public void loadUserSettings(AsyncCallback<String> callback) {
    String settings = LocalStore.kvGetString(SETTINGS_KEY);
    later(callback, settings == null ? DEFAULT_SETTINGS : settings);
  }

  @Override
  public void storeUserBackpack(String backpack, AsyncCallback<Void> callback) {
    LocalStore.kvPutString(BACKPACK_KEY, backpack);
    later(callback, null);
  }

  @Override
  public void storeUserSettings(String settings, AsyncCallback<Void> callback) {
    LocalStore.kvPutString(SETTINGS_KEY, settings);
    later(callback, null);
  }

  @Override
  public void hasUserFile(String fileName, AsyncCallback<Boolean> callback) {
    later(callback, LocalStore.kvGet(USER_FILE_PREFIX + fileName) != null);
  }

  @Override
  public void deleteUserFile(String fileName, AsyncCallback<Void> callback) {
    LocalStore.kvDelete(USER_FILE_PREFIX + fileName);
    later(callback, null);
  }

  @Override
  public void noop(AsyncCallback<Void> callback) {
    later(callback, null);
  }

  @Override
  public void getSharedBackpack(String backPackId, AsyncCallback<String> callback) {
    String backpack = LocalStore.kvGetString(SHARED_BACKPACK_PREFIX + backPackId);
    later(callback, backpack == null ? "[]" : backpack);
  }

  @Override
  public void storeSharedBackpack(String backPackId, String content, AsyncCallback<Void> callback) {
    LocalStore.kvPutString(SHARED_BACKPACK_PREFIX + backPackId, content);
    later(callback, null);
  }

  @Override
  public void deleteAccount(final AsyncCallback<String> callback) {
    // Local mode: "deleting the account" wipes the browser-side settings, backpack and
    // stored files. The caller only gets here when there are no projects left.
    LocalStore.await(LocalStore.kvClear(), new AsyncCallback<com.google.gwt.core.client.JavaScriptObject>() {
      @Override
      public void onFailure(Throwable caught) {
        callback.onFailure(caught);
      }

      @Override
      public void onSuccess(com.google.gwt.core.client.JavaScriptObject result) {
        callback.onSuccess("NONE");
      }
    });
  }

  @Override
  public void setAuthCode(String code, AsyncCallback<Void> callback) {
    later(callback, null);
  }

  @Override
  public void storeAppStoreSettings(String content, AsyncCallback<Void> callback) {
    LocalStore.kvPutString("user:appstore", content);
    later(callback, null);
  }
}
