// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.local;

import com.google.appinventor.client.utils.Uploader;
import com.google.appinventor.shared.rpc.ServerLayout;
import com.google.appinventor.shared.rpc.UploadResponse;
import com.google.appinventor.shared.rpc.UploadResponse.Status;
import com.google.appinventor.shared.rpc.project.UserProject;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.http.client.URL;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.FileUpload;

/**
 * Handles uploads (projects, media, extensions, keystores) in the browser,
 * in place of the server's upload servlet.
 */
public class LocalUploader extends Uploader {

  @Override
  public void upload(final FileUpload upload, String uploadUrl,
      final AsyncCallback<UploadResponse> callback) {
    String path = uploadUrl;
    int at = path.indexOf("/" + ServerLayout.UPLOAD_SERVLET + "/");
    if (at < 0) {
      callback.onFailure(new IllegalArgumentException("Invalid upload URL: " + uploadUrl));
      return;
    }
    path = path.substring(at + ServerLayout.UPLOAD_SERVLET.length() + 2);
    final String[] parts = path.split("/");
    final String kind = parts[0];
    final String rest = path.substring(kind.length() + (path.length() > kind.length() ? 1 : 0));

    LocalStore.await(LocalStore.readFileInput(upload.getElement()),
        new AsyncCallback<JavaScriptObject>() {
          @Override
          public void onSuccess(JavaScriptObject bytes) {
            handle(kind, parts, URL.decodePathSegment(rest), bytes, callback);
          }

          @Override
          public void onFailure(Throwable caught) {
            callback.onFailure(new RuntimeException("Failed to read file: " + caught.getMessage()));
          }
        });
  }

  /**
   * Uploads bytes that were read in JavaScript (for example from a file dropped onto the
   * page) to the browser store, as the upload servlet would for the given URL.
   */
  public static void uploadBytes(String uploadUrl, JavaScriptObject bytes,
      AsyncCallback<UploadResponse> callback) {
    String path = uploadUrl;
    int at = path.indexOf("/" + ServerLayout.UPLOAD_SERVLET + "/");
    if (at < 0) {
      callback.onFailure(new IllegalArgumentException("Invalid upload URL: " + uploadUrl));
      return;
    }
    path = path.substring(at + ServerLayout.UPLOAD_SERVLET.length() + 2);
    String[] parts = path.split("/");
    String kind = parts[0];
    String rest = path.substring(kind.length() + (path.length() > kind.length() ? 1 : 0));
    handle(kind, parts, URL.decodePathSegment(rest), bytes, callback);
  }

  private static void handle(String kind, String[] parts, String rest, JavaScriptObject bytes,
      final AsyncCallback<UploadResponse> callback) {
    if (ServerLayout.UPLOAD_PROJECT.equals(kind)) {
      LocalProjectService.importArchive(URL.decodePathSegment(parts[1]), bytes,
          new AsyncCallback<UserProject>() {
            @Override
            public void onSuccess(UserProject project) {
              callback.onSuccess(new UploadResponse(Status.SUCCESS, 0, project.toString()));
            }

            @Override
            public void onFailure(Throwable caught) {
              if ("NOT_PROJECT_ARCHIVE".equals(caught.getMessage())) {
                callback.onSuccess(new UploadResponse(Status.NOT_PROJECT_ARCHIVE));
              } else {
                callback.onFailure(caught);
              }
            }
          });
    } else if (ServerLayout.UPLOAD_FILE.equals(kind)) {
      // file/<projectId>/<fileId>
      int slash = rest.indexOf('/');
      long projectId = Long.parseLong(rest.substring(0, slash));
      String fileId = rest.substring(slash + 1);
      long modified = LocalStore.putBytes(projectId, fileId, bytes);
      // Let the write reach IndexedDB before the editor loads the file by URL.
      final UploadResponse response = new UploadResponse(Status.SUCCESS, modified);
      LocalStore.await(LocalStore.whenSaved(), new AsyncCallback<JavaScriptObject>() {
        @Override
        public void onSuccess(JavaScriptObject result) {
          callback.onSuccess(response);
        }

        @Override
        public void onFailure(Throwable caught) {
          callback.onSuccess(response);
        }
      });
    } else if (ServerLayout.UPLOAD_COMPONENT.equals(kind)) {
      String temp = LocalComponentService.putTempFile(bytes);
      callback.onSuccess(new UploadResponse(Status.SUCCESS, 0, temp));
    } else if (ServerLayout.UPLOAD_USERFILE.equals(kind)) {
      LocalStore.kvPut(LocalUserInfoService.USER_FILE_PREFIX + rest, bytes);
      callback.onSuccess(new UploadResponse(Status.SUCCESS, System.currentTimeMillis()));
    } else {
      callback.onFailure(new UnsupportedOperationException("Unsupported upload: " + kind));
    }
  }
}
