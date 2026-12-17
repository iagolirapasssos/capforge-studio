// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client;

import com.google.appinventor.client.utils.Urls;
import com.google.appinventor.common.version.GitBuildId;

/**
 * Handles reporting of bugs in the ODE client code.
 *
 */
public final class BugReport {

  /**
   * Returns an URL for creating a bug report (with some information already
   * filled in).
   */

  // CapForge Studio has no feedback server: reports open a new topic,
  // already filled in, in the CapForge discussion group.
  private static final String BUG_REPORT_FORM_LINK =
    "https://capforge.discourse.group/new-topic";

  // Keep the link short enough for every browser and for Discourse.
  private static final int MAX_FAULT_LENGTH = 1500;

  public static String getBugReportLink() {
    return getBugReportLink("");
  }

  /**
   * Returns an URL for creating a bug report after an internal error (with
   * some information already filled in).
   */
  public static String getBugReportLink(Throwable exception) {
    // TODO(lizlooney) - We should grep through our client code for "throw" and make all of our
    // exception messages contain an identifiable and searchable name. For example, we could name
    // our exceptions like Tropical Storms. (We could even upgrade them to Hurricanes if they happen
    // too often!)
    // TODO(lizlooney) - We need to use different code to get the stack trace so that it properly
    // handles the GWT UmbrellaException, which has multiple causes. Also, since our production
    // code is obfuscated, the stack trace may be much less important than the exception messages.
    return getBugReportLink(exception.toString());
  }

  /**
   * Returns an URL for creating a bug report.
   */
  private static String getBugReportLink(String additionalInformation) {
    long projectId = -1;        // Default value if the attempt to get the value fails...
    try {
      projectId = Ode.getInstance().getCurrentYoungAndroidProjectRootNode().getProjectId();
    } catch (Exception e) {
      // Not sure there is much we can do here!
    }
    String fault = additionalInformation == null ? "" : additionalInformation;
    if (fault.length() > MAX_FAULT_LENGTH) {
      fault = fault.substring(0, MAX_FAULT_LENGTH) + " ...";
    }
    String firstLine = fault.isEmpty() ? "" : fault.split("\n")[0];
    if (firstLine.length() > 80) {
      firstLine = firstLine.substring(0, 80) + "...";
    }
    String title = "Bug report: " + (firstLine.isEmpty() ? "CapForge Studio" : firstLine);
    StringBuilder body = new StringBuilder();
    body.append("What were you doing when this happened?\n\n\n");
    body.append("---\n");
    body.append("Version: ").append(GitBuildId.getVersion()).append("\n");
    body.append("Browser: ").append(getUserAgent()).append("\n");
    body.append("Project id: ").append(projectId).append("\n");
    if (!fault.isEmpty()) {
      body.append("\nError:\n```\n").append(fault).append("\n```\n");
    }
    return BUG_REPORT_FORM_LINK + "?title=" + Urls.escapeQueryParameter(title)
        + "&body=" + Urls.escapeQueryParameter(body.toString());
  }

  /**
   * Returns information regarding the user agent (aka browser).
   */
  private static native String getUserAgent() /*-{
    return navigator.userAgent;
  }-*/;
}
