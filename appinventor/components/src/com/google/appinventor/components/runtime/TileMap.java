// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the CapForge Studio contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.graphics.Bitmap;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.MediaUtil;
import com.google.appinventor.components.runtime.util.YailList;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A grid of tiles (ground, walls, coins, water...) drawn on a Canvas. Each tile is one character
 * of the map; the Tiles property says which picture or color each character shows.
 */
@DesignerComponent(version = YaVersion.TILEMAP_COMPONENT_VERSION,
    description = "<p>A map made of tiles for building game levels on a Canvas. Write the level "
        + "in <code>Map</code>, one line of characters per row (a dot is empty), and say in "
        + "<code>Tiles</code> what each character shows, for example "
        + "<code>#=ground.png; B=brick.png; W=#2196F3</code>. Tiles listed in "
        + "<code>SolidTiles</code> are floors and walls for the PhysicsWorld. Characters without "
        + "a picture are invisible markers, such as <code>P</code> for where the player "
        + "starts: find them with <code>FindTiles</code>. The map can be bigger than the screen: "
        + "set the Canvas WorldWidth and WorldHeight, or call <code>FitWorldToMap</code>.</p>",
    category = ComponentCategory.ANIMATION,
    nonVisible = true,
    iconName = "images/tilemap.svg")
@SimpleObject
public final class TileMap extends AndroidNonvisibleComponent implements OnDestroyListener {

  private static final String LOG_TAG = "TileMap";
  private static final char EMPTY = '.';

  private Canvas canvas;
  private int tileSize = 32;
  private String tilesText = "";
  private String solidText = "";
  private String mapText = "";
  private boolean visible = true;
  private char[][] grid = new char[0][0];
  private int columns = 0;
  private final Map<Character, String> tileSources = new HashMap<Character, String>();
  private final Map<Character, Integer> tileColors = new HashMap<Character, Integer>();
  private final Map<Character, Bitmap> tileBitmaps = new HashMap<Character, Bitmap>();
  private final java.util.Set<Character> solid = new java.util.HashSet<Character>();
  private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
  private final Paint colorPaint = new Paint();
  private int version = 0;

  public TileMap(ComponentContainer container) {
    super(container.$form());
    form.registerForOnDestroy(this);
  }

  @Override
  public void onDestroy() {
    if (canvas != null) {
      canvas.removeTileMap(this);
    }
  }

  // ---- properties ----

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COMPONENT
      + ":com.google.appinventor.components.runtime.Canvas")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The Canvas that shows this map.")
  public void Canvas(Canvas canvas) {
    if (this.canvas != null) {
      this.canvas.removeTileMap(this);
    }
    this.canvas = canvas;
    if (canvas != null) {
      canvas.addTileMap(this);
    }
  }

  @SimpleProperty
  public Canvas Canvas() {
    return canvas;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "32")
  @SimpleProperty
  public void TileSize(int size) {
    tileSize = Math.max(1, size);
    tileBitmaps.clear();
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The width and height of each tile, in pixels.")
  public int TileSize() {
    return tileSize;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA, defaultValue = "")
  @SimpleProperty
  public void Tiles(String tiles) {
    tilesText = tiles == null ? "" : tiles;
    tileSources.clear();
    tileColors.clear();
    tileBitmaps.clear();
    for (String part : tilesText.split("[;\\n]")) {
      int eq = part.indexOf('=');
      if (eq < 1) {
        continue;
      }
      String k = part.substring(0, eq).trim();
      String v = part.substring(eq + 1).trim();
      if (k.length() != 1 || v.isEmpty()) {
        continue;
      }
      char c = k.charAt(0);
      Integer color = parseColor(v);
      if (color != null) {
        tileColors.put(c, color);
      } else {
        tileSources.put(c, v);
      }
    }
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "What each character of the map shows: a picture or a color, for example "
          + "\"#=ground.png; B=brick.png; W=#2196F3\". Characters not listed are invisible.")
  public String Tiles() {
    return tilesText;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty
  public void SolidTiles(String tiles) {
    solidText = tiles == null ? "" : tiles;
    solid.clear();
    for (char c : solidText.toCharArray()) {
      if (!Character.isWhitespace(c) && c != ',' && c != ';') {
        solid.add(c);
      }
    }
    version++;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The characters of the tiles that are solid, like floors and walls, for "
          + "example \"#B\". Bodies of the PhysicsWorld stand on them and cannot pass through.")
  public String SolidTiles() {
    return solidText;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA, defaultValue = "")
  @SimpleProperty
  public void Map(String map) {
    mapText = map == null ? "" : map;
    String[] lines = mapText.replace("\r", "").split("[\\n/|]", -1);
    List<String> rows = new ArrayList<String>();
    for (String l : lines) {
      rows.add(l);
    }
    while (!rows.isEmpty() && rows.get(rows.size() - 1).trim().isEmpty()) {
      rows.remove(rows.size() - 1);
    }
    columns = 0;
    for (String r : rows) {
      columns = Math.max(columns, r.length());
    }
    grid = new char[rows.size()][columns];
    for (int y = 0; y < rows.size(); y++) {
      String r = rows.get(y);
      for (int x = 0; x < columns; x++) {
        char c = x < r.length() ? r.charAt(x) : EMPTY;
        grid[y][x] = c == ' ' ? EMPTY : c;
      }
    }
    changed();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The level: one line of characters per row, a dot for an empty tile. Rows "
          + "can also be separated by / .")
  public String Map() {
    StringBuilder sb = new StringBuilder();
    for (int y = 0; y < grid.length; y++) {
      if (y > 0) {
        sb.append('\n');
      }
      sb.append(grid[y]);
    }
    return sb.toString();
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty
  public void Visible(boolean visible) {
    this.visible = visible;
    changed();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Whether the tiles are drawn. Hidden tiles are still solid.")
  public boolean Visible() {
    return visible;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The number of columns.")
  public int Columns() {
    return columns;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR, description = "The number of rows.")
  public int Rows() {
    return grid.length;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The width of the whole map in pixels.")
  public int MapWidth() {
    return columns * tileSize;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The height of the whole map in pixels.")
  public int MapHeight() {
    return grid.length * tileSize;
  }

  // ---- methods ----

  @SimpleFunction(description = "The tile at a column and row (starting at 1). Returns an "
      + "empty text for an empty tile or outside the map.")
  public String GetTile(int column, int row) {
    char c = charAt(column - 1, row - 1);
    return c == EMPTY ? "" : String.valueOf(c);
  }

  @SimpleFunction(description = "Changes the tile at a column and row (starting at 1). Use an "
      + "empty text to clear it, for example when a coin is collected.")
  public void SetTile(int column, int row, String tile) {
    int x = column - 1, y = row - 1;
    if (y < 0 || y >= grid.length || x < 0 || x >= columns) {
      return;
    }
    grid[y][x] = tile == null || tile.isEmpty() || tile.charAt(0) == ' ' ? EMPTY : tile.charAt(0);
    changed();
  }

  @SimpleFunction(description = "The tile under a point of the world, in pixels.")
  public String TileAt(double x, double y) {
    return GetTile(ColumnAt(x), RowAt(y));
  }

  @SimpleFunction(description = "True when the point of the world (x, y) is on a solid tile.")
  public boolean IsSolidAt(double x, double y) {
    return isSolid(charAt(ColumnAt(x) - 1, RowAt(y) - 1));
  }

  @SimpleFunction(description = "The column (starting at 1) under an x position of the world.")
  public int ColumnAt(double x) {
    return (int) Math.floor(x / tileSize) + 1;
  }

  @SimpleFunction(description = "The row (starting at 1) under a y position of the world.")
  public int RowAt(double y) {
    return (int) Math.floor(y / tileSize) + 1;
  }

  @SimpleFunction(description = "The x position in the world of the left side of a column.")
  public int TileX(int column) {
    return (column - 1) * tileSize;
  }

  @SimpleFunction(description = "The y position in the world of the top of a row.")
  public int TileY(int row) {
    return (row - 1) * tileSize;
  }

  @SimpleFunction(description = "Finds every place of a tile in the map. Returns a list of "
      + "[column, row] pairs, for example to place enemies where the map has an E.")
  public YailList FindTiles(String tile) {
    List<Object> out = new ArrayList<Object>();
    if (tile != null && !tile.isEmpty()) {
      char t = tile.charAt(0);
      for (int y = 0; y < grid.length; y++) {
        for (int x = 0; x < columns; x++) {
          if (grid[y][x] == t) {
            List<Object> pair = new ArrayList<Object>();
            pair.add(x + 1);
            pair.add(y + 1);
            out.add(YailList.makeList(pair));
          }
        }
      }
    }
    return YailList.makeList(out);
  }

  @SimpleFunction(description = "Counts how many times a tile appears in the map.")
  public int CountTiles(String tile) {
    if (tile == null || tile.isEmpty()) {
      return 0;
    }
    char t = tile.charAt(0);
    int n = 0;
    for (char[] row : grid) {
      for (char c : row) {
        if (c == t) {
          n++;
        }
      }
    }
    return n;
  }

  @SimpleFunction(description = "Replaces every tile of one kind with another, for example "
      + "to turn markers into empty tiles.")
  public void ReplaceTiles(String tile, String newTile) {
    if (tile == null || tile.isEmpty()) {
      return;
    }
    char from = tile.charAt(0);
    char to = newTile == null || newTile.isEmpty() ? EMPTY : newTile.charAt(0);
    for (char[] row : grid) {
      for (int x = 0; x < row.length; x++) {
        if (row[x] == from) {
          row[x] = to;
        }
      }
    }
    changed();
  }

  @SimpleFunction(description = "Loads the map from a text file of the app's media, one line "
      + "per row. Useful to keep one file per level.")
  public void LoadMapFile(String fileName) {
    try {
      InputStream in = MediaUtil.openMedia(form, fileName);
      BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
      StringBuilder sb = new StringBuilder();
      String line;
      while ((line = r.readLine()) != null) {
        if (sb.length() > 0) {
          sb.append('\n');
        }
        sb.append(line);
      }
      r.close();
      Map(sb.toString());
    } catch (Exception e) {
      Log.e(LOG_TAG, "Unable to load map " + fileName, e);
      form.dispatchErrorOccurredEvent(this, "LoadMapFile", 2101, fileName);
    }
  }

  @SimpleFunction(description = "Makes the Canvas world exactly as big as this map, so the "
      + "camera can scroll over all of it.")
  public void FitWorldToMap() {
    if (canvas != null) {
      canvas.WorldWidth(MapWidth());
      canvas.WorldHeight(MapHeight());
    }
  }

  // ---- used by Canvas and PhysicsWorld ----

  int tileSize() {
    return tileSize;
  }

  int columns() {
    return columns;
  }

  int rows() {
    return grid.length;
  }

  int version() {
    return version;
  }

  Canvas canvas() {
    return canvas;
  }

  char charAt(int x, int y) {
    if (y < 0 || y >= grid.length || x < 0 || x >= columns) {
      return EMPTY;
    }
    return grid[y][x];
  }

  boolean isSolid(char c) {
    return c != EMPTY && solid.contains(c);
  }

  boolean isEmpty(char c) {
    return c == EMPTY;
  }

  private void changed() {
    version++;
    if (canvas != null) {
      canvas.invalidateView();
    }
  }

  private static Integer parseColor(String v) {
    if (!v.startsWith("#") || (v.length() != 7 && v.length() != 9)) {
      return null;
    }
    try {
      long n = Long.parseLong(v.substring(1), 16);
      if (v.length() == 7) {
        n |= 0xFF000000L;
      } else {
        // #AARRGGBB
        n = n & 0xFFFFFFFFL;
      }
      return (int) n;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private Bitmap bitmapFor(char c, int px) {
    Bitmap bm = tileBitmaps.get(c);
    if (bm != null || !tileSources.containsKey(c)) {
      return bm;
    }
    try {
      Drawable d = MediaUtil.getBitmapDrawable(form, tileSources.get(c));
      if (d instanceof BitmapDrawable) {
        Bitmap src = ((BitmapDrawable) d).getBitmap();
        bm = Bitmap.createScaledBitmap(src, Math.max(1, px), Math.max(1, px), true);
      }
    } catch (Exception e) {
      Log.e(LOG_TAG, "Unable to load tile " + tileSources.get(c), e);
    }
    if (bm == null) {
      // Remember the failure so we do not retry every frame.
      bm = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
    }
    tileBitmaps.put(c, bm);
    return bm;
  }

  /** Draws the visible part of the map. The canvas is already moved by the camera. */
  void drawOn(android.graphics.Canvas c, float density, float camX, float camY,
      int viewW, int viewH) {
    if (!visible || grid.length == 0) {
      return;
    }
    int px = (int) Math.ceil(tileSize * density);
    int x0 = Math.max(0, (int) Math.floor(camX / tileSize));
    int y0 = Math.max(0, (int) Math.floor(camY / tileSize));
    int x1 = Math.min(columns - 1, (int) Math.floor((camX + viewW) / tileSize));
    int y1 = Math.min(grid.length - 1, (int) Math.floor((camY + viewH) / tileSize));
    RectF dst = new RectF();
    for (int y = y0; y <= y1; y++) {
      for (int x = x0; x <= x1; x++) {
        char ch = grid[y][x];
        if (ch == EMPTY) {
          continue;
        }
        float left = x * tileSize * density;
        float top = y * tileSize * density;
        dst.set(left, top, left + px, top + px);
        Integer color = tileColors.get(ch);
        if (color != null) {
          colorPaint.setColor(color);
          c.drawRect(dst, colorPaint);
          continue;
        }
        Bitmap bm = bitmapFor(ch, px);
        if (bm != null && bm.getWidth() > 1) {
          c.drawBitmap(bm, null, dst, paint);
        }
      }
    }
  }
}
