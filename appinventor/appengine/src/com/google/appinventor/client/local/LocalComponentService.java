// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.appinventor.shared.rpc.component.ComponentImportResponse;
import com.google.appinventor.shared.rpc.component.ComponentImportResponse.Status;
import com.google.appinventor.shared.rpc.component.ComponentServiceAsync;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidComponentNode;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Imports extensions (.aix) into projects kept in the browser.
 */
public class LocalComponentService implements ComponentServiceAsync {
  private static final Map<String, JavaScriptObject> TEMP_FILES = new HashMap<>();
  private static int nextTemp = 1;

  /** Keeps uploaded bytes until importComponentToProject asks for them. */
  static String putTempFile(JavaScriptObject bytes) {
    String name = "__TEMP__local" + (nextTemp++);
    TEMP_FILES.put(name, bytes);
    return name;
  }

  @Override
  public void importComponentToProject(final String fileOrUrl, final long projectId,
      final String folderPath, final AsyncCallback<ComponentImportResponse> callback) {
    JavaScriptObject bytes = TEMP_FILES.remove(fileOrUrl);
    if (bytes != null) {
      importBytes(bytes, projectId, folderPath, callback);
      return;
    }
    if (!fileOrUrl.startsWith("http://") && !fileOrUrl.startsWith("https://")) {
      ComponentImportResponse response = new ComponentImportResponse(Status.UNKNOWN_URL);
      response.setProjectId(projectId);
      callback.onSuccess(response);
      return;
    }
    LocalStore.await(LocalStore.fetchBytes(fileOrUrl), new AsyncCallback<JavaScriptObject>() {
      @Override
      public void onSuccess(JavaScriptObject result) {
        importBytes(result, projectId, folderPath, callback);
      }

      @Override
      public void onFailure(Throwable caught) {
        ComponentImportResponse response = new ComponentImportResponse(Status.FAILED);
        response.setProjectId(projectId);
        response.setMessage("Could not download the extension: " + caught.getMessage());
        callback.onSuccess(response);
      }
    });
  }

  private static void importBytes(JavaScriptObject bytes, final long projectId, String folderPath,
      final AsyncCallback<ComponentImportResponse> callback) {
    LocalStore.await(importExtension((double) projectId, bytes, folderPath),
        new AsyncCallback<JavaScriptObject>() {
          @Override
          public void onSuccess(JavaScriptObject result) {
            Status status = Status.valueOf(field(result, "status"));
            ComponentImportResponse response = new ComponentImportResponse(status);
            response.setProjectId(projectId);
            String message = field(result, "message");
            if (message != null) {
              response.setMessage(message);
            }
            if (status == Status.IMPORTED || status == Status.UPGRADED) {
              Map<String, String> types = new TreeMap<>();
              JavaScriptObject typeMap = object(result, "types");
              JsArrayString keys = LocalStore.keys(typeMap);
              for (int i = 0; i < keys.length(); i++) {
                types.put(keys.get(i), field(typeMap, keys.get(i)));
              }
              List<ProjectNode> nodes = new ArrayList<>();
              JsArrayString files = (JsArrayString) object(result, "files");
              for (int i = 0; i < files.length(); i++) {
                nodes.add(new YoungAndroidComponentNode(StorageUtil.basename(files.get(i)),
                    files.get(i)));
              }
              response.setComponentTypes(types);
              response.setNodes(nodes);
            }
            callback.onSuccess(response);
          }

          @Override
          public void onFailure(Throwable caught) {
            ComponentImportResponse response = new ComponentImportResponse(Status.FAILED);
            response.setProjectId(projectId);
            response.setMessage(caught.getMessage());
            callback.onSuccess(response);
          }
        });
  }

  private static native JavaScriptObject importExtension(double id, JavaScriptObject bytes,
      String folderPath) /*-{
    return $wnd.AILocal.importExtension(id, bytes, folderPath);
  }-*/;

  private static native String field(JavaScriptObject o, String key) /*-{
    var v = o[key];
    return v == null ? null : String(v);
  }-*/;

  private static native JavaScriptObject object(JavaScriptObject o, String key) /*-{
    return o[key];
  }-*/;

  @Override
  public void renameImportedComponent(String fullyQualifiedName, String newName, long projectId,
      AsyncCallback<Void> callback) {
    String file = "assets/external_comps/" + fullyQualifiedName + "/component.json";
    String text = LocalStore.getText(projectId, file);
    if (text != null) {
      LocalStore.putText(projectId, file, rename(text, newName));
    }
    final AsyncCallback<Void> cb = callback;
    Scheduler.get().scheduleDeferred(() -> cb.onSuccess(null));
  }

  private static native String rename(String json, String newName) /*-{
    var o = JSON.parse(json);
    o.name = newName;
    return JSON.stringify(o, null, 2);
  }-*/;

  @Override
  public void deleteImportedComponent(String fullyQualifiedName, long projectId,
      AsyncCallback<Void> callback) {
    String prefix = "assets/external_comps/" + fullyQualifiedName + "/";
    for (String file : LocalStore.listFiles(projectId)) {
      if (file.startsWith(prefix)) {
        LocalStore.deleteFile(projectId, file);
      }
    }
    final AsyncCallback<Void> cb = callback;
    Scheduler.get().scheduleDeferred(() -> cb.onSuccess(null));
  }
}
