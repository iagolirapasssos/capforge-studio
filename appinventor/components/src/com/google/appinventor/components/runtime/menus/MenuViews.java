// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.menus;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Builds the rows of the menus drawn by CapForge itself (bottom sheet and side menu).
 */
public final class MenuViews {
  /** Called with the 1-based index and the text of the row that was tapped. */
  public interface OnRow {
    void onRow(int index, String text);
  }

  private MenuViews() {
  }

  public static int dp(Context context, float value) {
    return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
        context.getResources().getDisplayMetrics()));
  }

  public static TextView title(Context context, String text, int color, float size) {
    TextView view = new TextView(context);
    view.setText(text);
    view.setTextColor(color);
    view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
    view.setTypeface(Typeface.DEFAULT_BOLD);
    int pad = dp(context, 16);
    view.setPadding(pad, pad, pad, dp(context, 8));
    return view;
  }

  public static TextView row(Context context, final int index, final String text, int color,
      float size, final OnRow listener) {
    TextView view = new TextView(context);
    view.setText(text);
    view.setTextColor(color);
    view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
    view.setGravity(Gravity.CENTER_VERTICAL);
    view.setMinHeight(dp(context, 48));
    int pad = dp(context, 16);
    view.setPadding(pad, dp(context, 12), pad, dp(context, 12));
    TypedArray a = context.obtainStyledAttributes(
        new int[] {android.R.attr.selectableItemBackground});
    view.setBackground(a.getDrawable(0));
    a.recycle();
    view.setClickable(true);
    view.setFocusable(true);
    view.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        listener.onRow(index, text);
      }
    });
    return view;
  }

  public static LinearLayout column(Context context) {
    LinearLayout layout = new LinearLayout(context);
    layout.setOrientation(LinearLayout.VERTICAL);
    return layout;
  }
}
