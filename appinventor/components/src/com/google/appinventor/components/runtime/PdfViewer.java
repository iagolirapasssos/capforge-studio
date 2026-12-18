// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.ListView;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.AsynchUtil;
import com.google.appinventor.components.runtime.util.MediaUtil;

import java.io.File;

/**
 * Shows a PDF document inside the app, page by page, with no other app needed.
 */
@DesignerComponent(version = YaVersion.PDFVIEWER_COMPONENT_VERSION,
    description = "Shows a PDF document inside the app, page by page. The Source can be a "
        + "media file, a file on the device or a web address. Pinch to zoom.",
    category = ComponentCategory.USERINTERFACE,
    iconName = "images/pdfViewer.svg")
@SimpleObject
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public class PdfViewer extends AndroidViewComponent {

  private final HorizontalScrollView root;
  private final ListView list;
  private final Form form;
  private final float density;
  private final LruCache<Integer, Bitmap> cache;
  private PdfRenderer renderer;
  private ParcelFileDescriptor descriptor;
  private String source = "";
  private int pageCount = 0;
  private int currentPage = 0;
  private int backgroundColor = 0xFFE5E7EB;
  private int pageSpacing = 8;
  private float zoom = 1f;
  private boolean zoomEnabled = true;

  public PdfViewer(ComponentContainer container) {
    super(container);
    form = container.$form();
    density = form.getResources().getDisplayMetrics().density;
    int maxKb = (int) Math.min(Runtime.getRuntime().maxMemory() / 1024 / 6, 64 * 1024);
    cache = new LruCache<Integer, Bitmap>(maxKb) {
      @Override
      protected int sizeOf(Integer key, Bitmap value) {
        return value.getByteCount() / 1024;
      }
    };
    root = new HorizontalScrollView(form);
    root.setFillViewport(true);
    list = new ListView(form);
    root.addView(list, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    list.setDivider(null);
    list.setAdapter(adapter);
    list.setOnScrollListener(new AbsListView.OnScrollListener() {
      @Override
      public void onScrollStateChanged(AbsListView view, int state) {
      }

      @Override
      public void onScroll(AbsListView view, int first, int visible, int total) {
        if (pageCount == 0 || visible == 0) {
          return;
        }
        int middle = first + visible / 2;
        int page = Math.min(pageCount, middle + 1);
        if (page != currentPage) {
          currentPage = page;
          PageChanged(page);
        }
      }
    });
    final ScaleGestureDetector scaler = new ScaleGestureDetector(form,
        new ScaleGestureDetector.SimpleOnScaleGestureListener() {
          @Override
          public boolean onScale(ScaleGestureDetector d) {
            setZoom(zoom * d.getScaleFactor());
            return true;
          }
        });
    list.setOnTouchListener(new View.OnTouchListener() {
      @Override
      public boolean onTouch(View v, MotionEvent e) {
        if (zoomEnabled) {
          scaler.onTouchEvent(e);
          if (scaler.isInProgress()) {
            return true;
          }
        }
        return false;
      }
    });
    applyBackground();
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    Height(LENGTH_FILL_PARENT);
  }

  @Override
  public View getView() {
    return root;
  }

  private final BaseAdapter adapter = new BaseAdapter() {
    @Override
    public int getCount() {
      return pageCount;
    }

    @Override
    public Object getItem(int position) {
      return position;
    }

    @Override
    public long getItemId(int position) {
      return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
      ImageView image = convertView instanceof ImageView ? (ImageView) convertView
          : new ImageView(form);
      image.setAdjustViewBounds(true);
      image.setScaleType(ImageView.ScaleType.FIT_CENTER);
      int gap = Math.round(pageSpacing * density / 2);
      image.setPadding(0, gap, 0, gap);
      image.setImageBitmap(page(position, parent.getWidth()));
      return image;
    }
  };

  private Bitmap page(int index, int viewWidth) {
    if (renderer == null || index < 0 || index >= pageCount) {
      return null;
    }
    int width = Math.max(1, viewWidth > 0 ? viewWidth : 800);
    Bitmap cached = cache.get(index);
    if (cached != null && cached.getWidth() == width) {
      return cached;
    }
    try {
      PdfRenderer.Page p = renderer.openPage(index);
      int height = Math.max(1, Math.round(width * (float) p.getHeight() / p.getWidth()));
      Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
      bitmap.eraseColor(Color.WHITE);
      p.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
      p.close();
      cache.put(index, bitmap);
      return bitmap;
    } catch (RuntimeException e) {
      ErrorOccurred(String.valueOf(e.getMessage()));
      return null;
    }
  }

  private void setZoom(float value) {
    float z = Math.max(1f, Math.min(4f, value));
    if (Math.abs(z - zoom) < 0.02f) {
      return;
    }
    zoom = z;
    cache.evictAll();
    ViewGroup.LayoutParams lp = list.getLayoutParams();
    lp.width = zoom <= 1f ? ViewGroup.LayoutParams.MATCH_PARENT
        : Math.round(root.getWidth() * zoom);
    list.setLayoutParams(lp);
    adapter.notifyDataSetChanged();
  }

  private void applyBackground() {
    root.setBackgroundColor(backgroundColor);
    list.setBackgroundColor(backgroundColor);
  }

  private void closeDocument() {
    cache.evictAll();
    try {
      if (renderer != null) {
        renderer.close();
      }
      if (descriptor != null) {
        descriptor.close();
      }
    } catch (Exception e) {
      // already closed
    }
    renderer = null;
    descriptor = null;
    pageCount = 0;
    currentPage = 0;
  }

  /**
   * The PDF to show: a media file, a file on the device or a web address.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_ASSET, defaultValue = "")
  @SimpleProperty(description = "The PDF to show: a media file, a file on the device "
      + "or a web address (https://...).")
  public void Source(final String path) {
    source = path == null ? "" : path;
    closeDocument();
    adapter.notifyDataSetChanged();
    if (source.isEmpty()) {
      return;
    }
    if (Build.VERSION.SDK_INT < 21) {
      ErrorOccurred("PDF viewing needs Android 5 or newer.");
      return;
    }
    final String wanted = source;
    AsynchUtil.runAsynchronously(new Runnable() {
      @Override
      public void run() {
        try {
          File file = MediaUtil.copyMediaToTempFile(form, wanted);
          final ParcelFileDescriptor fd =
              ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
          final PdfRenderer r = new PdfRenderer(fd);
          form.runOnUiThread(new Runnable() {
            @Override
            public void run() {
              if (!wanted.equals(source)) {
                r.close();
                return;
              }
              descriptor = fd;
              renderer = r;
              pageCount = r.getPageCount();
              currentPage = pageCount > 0 ? 1 : 0;
              adapter.notifyDataSetChanged();
              list.setSelection(0);
              DocumentLoaded(pageCount);
            }
          });
        } catch (final Exception e) {
          form.runOnUiThread(new Runnable() {
            @Override
            public void run() {
              ErrorOccurred("Could not open the PDF: " + e.getMessage());
            }
          });
        }
      }
    });
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String Source() {
    return source;
  }

  /**
   * The number of pages in the document.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The number of pages in the document.")
  public int PageCount() {
    return pageCount;
  }

  /**
   * The page on screen now, starting at 1.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The page on screen now, starting at 1.")
  public int CurrentPage() {
    return currentPage;
  }

  /**
   * The color behind the pages.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFFE5E7EB")
  @SimpleProperty(description = "The color behind the pages.")
  public void BackgroundColor(int argb) {
    backgroundColor = argb;
    applyBackground();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int BackgroundColor() {
    return backgroundColor;
  }

  /**
   * The space between pages, in pixels.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "8")
  @SimpleProperty(description = "The space between pages, in pixels.")
  public void PageSpacing(int value) {
    pageSpacing = Math.max(0, value);
    adapter.notifyDataSetChanged();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int PageSpacing() {
    return pageSpacing;
  }

  /**
   * Whether the user can pinch to zoom.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "True")
  @SimpleProperty(description = "Whether the user can pinch to zoom.")
  public void ZoomEnabled(boolean enabled) {
    zoomEnabled = enabled;
    if (!enabled) {
      setZoom(1f);
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean ZoomEnabled() {
    return zoomEnabled;
  }

  /**
   * The zoom level, from 1 (page fits the width) to 4.
   */
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The zoom level, from 1 (the page fits the width) to 4.")
  public void Zoom(float value) {
    setZoom(value);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public float Zoom() {
    return zoom;
  }

  @SimpleFunction(description = "Shows the given page, starting at 1.")
  public void GoToPage(int page) {
    if (pageCount == 0) {
      return;
    }
    int p = Math.max(1, Math.min(pageCount, page));
    list.setSelection(p - 1);
    if (p != currentPage) {
      currentPage = p;
      PageChanged(p);
    }
  }

  @SimpleFunction(description = "Shows the next page.")
  public void NextPage() {
    GoToPage(currentPage + 1);
  }

  @SimpleFunction(description = "Shows the previous page.")
  public void PreviousPage() {
    GoToPage(currentPage - 1);
  }

  @SimpleEvent(description = "The PDF was opened. pageCount is the number of pages.")
  public void DocumentLoaded(int pageCount) {
    EventDispatcher.dispatchEvent(this, "DocumentLoaded", pageCount);
  }

  @SimpleEvent(description = "Another page is on screen now.")
  public void PageChanged(int page) {
    EventDispatcher.dispatchEvent(this, "PageChanged", page);
  }

  @SimpleEvent(description = "The PDF could not be opened or shown.")
  public void ErrorOccurred(String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", message);
  }
}
