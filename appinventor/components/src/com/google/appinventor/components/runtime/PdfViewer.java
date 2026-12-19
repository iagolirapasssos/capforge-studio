// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.pdf.PdfRenderer;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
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
    description = "Shows a PDF document inside the app. The Source can be a media file, a "
        + "file on the device or a web address (Url). PageStyle picks how pages move: Scroll "
        + "(one long list, pinch to zoom), Book (drag or tap the edge to turn the page like "
        + "a paper book) or Slide (swipe page by page).",
    category = ComponentCategory.USERINTERFACE,
    iconName = "images/pdfViewer.svg")
@SimpleObject
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public class PdfViewer extends AndroidViewComponent {

  private final FrameLayout frame;
  private final FrameLayout pager;
  private final ImageView under;
  private final ImageView over;
  private final View shade;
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
  private String pageStyle = "Scroll";
  private String url = "";
  private boolean animating = false;
  private int dragDir = 0;          // 1 turning forward, -1 turning back, 0 none
  private float downX;
  private boolean dragging = false;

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
    frame = new FrameLayout(form);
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
    frame.addView(root, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    pager = new FrameLayout(form);
    under = new ImageView(form);
    over = new ImageView(form);
    shade = new View(form);
    shade.setBackgroundColor(Color.BLACK);
    shade.setAlpha(0f);
    for (ImageView v : new ImageView[] {under, over}) {
      v.setScaleType(ImageView.ScaleType.FIT_XY);
    }
    FrameLayout.LayoutParams full = new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    pager.addView(under, full);
    pager.addView(shade, new FrameLayout.LayoutParams(full));
    pager.addView(over, new FrameLayout.LayoutParams(full));
    pager.setVisibility(View.GONE);
    frame.addView(pager, new FrameLayout.LayoutParams(full));
    final int slop = ViewConfiguration.get(form).getScaledTouchSlop();
    pager.setOnTouchListener(new View.OnTouchListener() {
      @Override
      public boolean onTouch(View v, MotionEvent e) {
        return pagerTouch(e, slop);
      }
    });
    pager.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
      @Override
      public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or,
          int ob) {
        if (r - l != or - ol || b - t != ob - ot) {
          showSingle();
        }
      }
    });
    applyBackground();
    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    Height(LENGTH_FILL_PARENT);
  }

  @Override
  public View getView() {
    return frame;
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
    pager.setBackgroundColor(backgroundColor);
    showSingle();
  }

  // ------------------------------------------------------------ Book and Slide
  private boolean single() {
    return !"Scroll".equals(pageStyle);
  }

  /** A whole page the size of the viewer: the PDF page centred on the background. */
  private Bitmap sheet(int index) {
    int w = pager.getWidth();
    int h = pager.getHeight();
    if (w <= 0 || h <= 0 || renderer == null || index < 0 || index >= pageCount) {
      return null;
    }
    Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(out);
    c.drawColor(backgroundColor);
    int gap = Math.round(pageSpacing * density);
    Bitmap page = page(index, w - 2 * gap);
    if (page != null) {
      float scale = Math.min((w - 2f * gap) / page.getWidth(), (h - 2f * gap) / page.getHeight());
      float pw = page.getWidth() * scale;
      float ph = page.getHeight() * scale;
      RectF dst = new RectF((w - pw) / 2, (h - ph) / 2, (w + pw) / 2, (h + ph) / 2);
      Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
      c.drawBitmap(page, new Rect(0, 0, page.getWidth(), page.getHeight()), dst, paint);
      if ("Book".equals(pageStyle)) {
        // The fold of the book along the left edge of the page.
        Paint fold = new Paint();
        float fw = Math.max(8f, pw * 0.06f);
        fold.setShader(new LinearGradient(dst.left, 0, dst.left + fw, 0,
            0x55000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(dst.left, dst.top, dst.left + fw, dst.bottom, fold);
      }
    }
    return out;
  }

  private void resetTurn() {
    over.setRotationY(0f);
    over.setTranslationX(0f);
    under.setTranslationX(0f);
    shade.setAlpha(0f);
    over.setPivotX(0f);
    over.setPivotY(pager.getHeight() / 2f);
    over.setCameraDistance(8000 * density);
    dragDir = 0;
  }

  private void showSingle() {
    if (!single() || animating) {
      return;
    }
    resetTurn();
    over.setImageBitmap(currentPage > 0 ? sheet(currentPage - 1) : null);
    under.setImageBitmap(null);
  }

  /** Puts the two layers in place for a turn: forward (1) or back (-1). */
  private boolean startTurn(int dir) {
    if (pageCount == 0 || (dir > 0 && currentPage >= pageCount) || (dir < 0 && currentPage <= 1)) {
      return false;
    }
    resetTurn();
    dragDir = dir;
    if ("Book".equals(pageStyle)) {
      if (dir > 0) {
        over.setImageBitmap(sheet(currentPage - 1));
        under.setImageBitmap(sheet(currentPage));
      } else {
        over.setImageBitmap(sheet(currentPage - 2));
        under.setImageBitmap(sheet(currentPage - 1));
        over.setRotationY(-90f);
      }
    } else {
      over.setImageBitmap(sheet(currentPage - 1));
      under.setImageBitmap(sheet(currentPage - 1 + dir));
      under.setTranslationX(dir * pager.getWidth());
    }
    return true;
  }

  /** Moves the turn to a fraction from 0 (not started) to 1 (finished). */
  private void setTurn(float f) {
    f = Math.max(0f, Math.min(1f, f));
    int w = pager.getWidth();
    if ("Book".equals(pageStyle)) {
      float angle = dragDir > 0 ? -90f * f : -90f * (1f - f);
      over.setRotationY(angle);
      shade.setAlpha(0.35f * (1f - Math.abs(angle) / 90f) * (dragDir > 0 ? f : 1f - f) + 0.15f * Math.abs(angle) / 90f);
    } else {
      over.setTranslationX(-dragDir * w * f);
      under.setTranslationX(dragDir * w * (1f - f));
    }
  }

  private float turnFraction() {
    int w = Math.max(1, pager.getWidth());
    if ("Book".equals(pageStyle)) {
      float a = Math.abs(over.getRotationY()) / 90f;
      return dragDir > 0 ? a : 1f - a;
    }
    return Math.abs(over.getTranslationX()) / w;
  }

  private void finishTurn(final boolean complete) {
    final float from = turnFraction();
    final float to = complete ? 1f : 0f;
    final int dir = dragDir;
    animating = true;
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(from, to);
    a.setDuration((long) (120 + 380 * Math.abs(to - from)));
    a.setInterpolator(new DecelerateInterpolator());
    a.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
      @Override
      public void onAnimationUpdate(android.animation.ValueAnimator va) {
        setTurn((Float) va.getAnimatedValue());
      }
    });
    a.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd(Animator animation) {
        animating = false;
        if (complete) {
          currentPage += dir;
          list.setSelection(currentPage - 1);
          showSingle();
          PageChanged(currentPage);
        } else {
          showSingle();
        }
      }
    });
    a.start();
  }

  private void turn(int dir) {
    if (animating) {
      return;
    }
    if (startTurn(dir)) {
      finishTurn(true);
    }
  }

  private boolean pagerTouch(MotionEvent e, int slop) {
    if (animating) {
      return true;
    }
    int w = Math.max(1, pager.getWidth());
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        downX = e.getX();
        dragging = false;
        return true;
      case MotionEvent.ACTION_MOVE: {
        float dx = e.getX() - downX;
        if (!dragging && Math.abs(dx) > slop) {
          dragging = startTurn(dx < 0 ? 1 : -1);
        }
        if (dragging) {
          setTurn(dragDir > 0 ? -dx / w : dx / w);
        }
        return true;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        if (dragging) {
          finishTurn(e.getActionMasked() == MotionEvent.ACTION_UP && turnFraction() > 0.25f);
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
          // A tap near an edge turns the page too.
          if (e.getX() > w * 0.7f) {
            turn(1);
          } else if (e.getX() < w * 0.3f) {
            turn(-1);
          }
        }
        dragging = false;
        return true;
      default:
        return true;
    }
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
              showSingle();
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
   * A web address of a PDF to show. Setting it opens the document, like Source.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(description = "A web address (https://...) of a PDF to show. Setting it "
      + "opens that document, like Source does for a media file.")
  public void Url(String value) {
    url = value == null ? "" : value.trim();
    if (!url.isEmpty()) {
      Source(url);
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String Url() {
    return url;
  }

  /**
   * How the pages move: Scroll, Book or Slide.
   */
  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHOICES,
      defaultValue = "Scroll", editorArgs = {"Scroll", "Book", "Slide"})
  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "How the pages move: Scroll (one long list, pinch to zoom), Book (the page "
          + "turns like paper when you drag it or tap the edge) or Slide (swipe page by page).")
  public void PageStyle(String value) {
    if (!"Scroll".equals(value) && !"Book".equals(value) && !"Slide".equals(value)) {
      return;
    }
    pageStyle = value;
    root.setVisibility(single() ? View.GONE : View.VISIBLE);
    pager.setVisibility(single() ? View.VISIBLE : View.GONE);
    if (single()) {
      setZoom(1f);
    }
    showSingle();
  }

  @SimpleProperty
  public String PageStyle() {
    return pageStyle;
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
    if (single() && !animating && Math.abs(p - currentPage) == 1) {
      turn(p - currentPage);
      return;
    }
    list.setSelection(p - 1);
    if (single() && !animating) {
      currentPage = p;
      showSingle();
    }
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
