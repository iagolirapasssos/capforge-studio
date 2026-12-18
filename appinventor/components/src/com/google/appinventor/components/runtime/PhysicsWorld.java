// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 the CapForge Studio contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.os.Handler;
import android.os.SystemClock;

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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Simple 2D physics for the sprites (Ball and ImageSprite) of a Canvas:
 * gravity, mass, bounciness, friction, collision boxes and solid walls.
 *
 * Add a sprite with AddBody, choose its body type ("dynamic" falls and is
 * pushed, "static" never moves, "kinematic" moves only by its velocity), and
 * the world moves it about 60 times a second. Bodies do not rotate.
 */
@DesignerComponent(version = YaVersion.PHYSICSWORLD_COMPONENT_VERSION,
    description = "<p>Adds 2D physics to the sprites of a Canvas: gravity, mass, bounciness, "
        + "friction, collision boxes and solid edges. Call <code>AddBody</code> for each Ball or "
        + "ImageSprite, for example in Screen1.Initialize. Dynamic bodies fall and bounce, static "
        + "bodies are floors and walls, kinematic bodies move only by their velocity. "
        + "<code>Collision</code> tells you when two bodies touch and <code>HitEdge</code> when a "
        + "body touches the edge of the Canvas.</p>",
    category = ComponentCategory.ANIMATION,
    nonVisible = true,
    iconName = "images/physicsworld.svg")
@SimpleObject
public final class PhysicsWorld extends AndroidNonvisibleComponent implements OnDestroyListener {

  private static final long FRAME_MS = 16;
  private static final double SLOP = 0.5;
  private static final double CORRECTION = 0.8;

  private static final int DYNAMIC = 0;
  private static final int STATIC = 1;
  private static final int KINEMATIC = 2;

  private static class Body {
    final Sprite sprite;
    int type = DYNAMIC;
    double vx, vy;
    double mass = 1, invMass = 1;
    double bounciness = 0.3, friction = 0.2;
    boolean circle;
    double boxW = -1, boxH = -1, offX, offY;
    boolean onGround;

    Body(Sprite sprite) {
      this.sprite = sprite;
      this.circle = sprite instanceof Ball;
    }

    double w() { return boxW > 0 ? boxW : sprite.Width(); }
    double h() { return boxH > 0 ? boxH : sprite.Height(); }
    double cx() { return sprite.xLeft + sprite.Width() / 2.0 + offX; }
    double cy() { return sprite.yTop + sprite.Height() / 2.0 + offY; }
    double r() { return Math.min(w(), h()) / 2.0; }

    void moveBy(double dx, double dy) {
      if (dx == 0 && dy == 0) return;
      sprite.MoveTo(sprite.X() + dx, sprite.Y() + dy);
    }

    void setMass(double m) {
      mass = m > 0 ? m : 1;
      invMass = type == DYNAMIC ? 1.0 / mass : 0;
    }
  }

  /** A solid block of tiles, used like a static body. */
  private static final class TileBody extends Body {
    double x, y, tw, th;

    TileBody() {
      super(null);
      type = STATIC;
      invMass = 0;
      mass = 0;
      bounciness = 0;
      friction = 0.6;
      circle = false;
    }

    @Override double w() { return tw; }
    @Override double h() { return th; }
    @Override double cx() { return x + tw / 2.0; }
    @Override double cy() { return y + th / 2.0; }
    @Override void moveBy(double dx, double dy) { }
  }

  /** The solid tiles of a map merged into rectangles, rebuilt when the map changes. */
  private static final class MapInfo {
    final TileMap map;
    int version = -1;
    final List<double[]> rects = new ArrayList<double[]>();

    MapInfo(TileMap map) {
      this.map = map;
    }

    void refresh() {
      if (version == map.version()) {
        return;
      }
      version = map.version();
      rects.clear();
      int cols = map.columns(), rows = map.rows(), ts = map.tileSize();
      boolean[][] used = new boolean[rows][cols];
      for (int y = 0; y < rows; y++) {
        for (int x = 0; x < cols; x++) {
          if (used[y][x] || !map.isSolid(map.charAt(x, y))) {
            continue;
          }
          int x2 = x;
          while (x2 + 1 < cols && !used[y][x2 + 1] && map.isSolid(map.charAt(x2 + 1, y))) {
            x2++;
          }
          int y2 = y;
          outer:
          while (y2 + 1 < rows) {
            for (int k = x; k <= x2; k++) {
              if (used[y2 + 1][k] || !map.isSolid(map.charAt(k, y2 + 1))) {
                break outer;
              }
            }
            y2++;
          }
          for (int yy = y; yy <= y2; yy++) {
            for (int xx = x; xx <= x2; xx++) {
              used[yy][xx] = true;
            }
          }
          rects.add(new double[] {x * ts, y * ts, (x2 - x + 1) * ts, (y2 - y + 1) * ts});
        }
      }
    }
  }

  private final List<MapInfo> maps = new ArrayList<MapInfo>();
  private final Set<String> tileContacts = new HashSet<String>();
  private final TileBody tileBody = new TileBody();

  private final Map<Sprite, Body> bodies = new LinkedHashMap<Sprite, Body>();
  private final Set<String> contacts = new HashSet<String>();
  private final Handler handler = new Handler();
  private boolean enabled = true;
  private double gravityX = 0;
  private double gravityY = 9.8;
  private double pixelsPerMeter = 50;
  private boolean solidEdges = true;
  private long lastTick;
  private boolean running;

  private final Runnable tick = new Runnable() {
    @Override
    public void run() {
      if (!running) {
        return;
      }
      long now = SystemClock.uptimeMillis();
      double dt = Math.min(0.05, Math.max(0.001, (now - lastTick) / 1000.0));
      lastTick = now;
      if (enabled && !bodies.isEmpty()) {
        step(dt / 2);
        step(dt / 2);
      }
      handler.postDelayed(this, FRAME_MS);
    }
  };

  public PhysicsWorld(ComponentContainer container) {
    super(container.$form());
    form.registerForOnDestroy(this);
    start();
  }

  private void start() {
    if (!running) {
      running = true;
      lastTick = SystemClock.uptimeMillis();
      handler.postDelayed(tick, FRAME_MS);
    }
  }

  @Override
  public void onDestroy() {
    running = false;
    handler.removeCallbacks(tick);
  }

  // ---- properties ----

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "When false, the world pauses and no body moves.")
  public boolean Enabled() {
    return enabled;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty
  public void Enabled(boolean enabled) {
    this.enabled = enabled;
    lastTick = SystemClock.uptimeMillis();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Gravity pulling down, in meters per second squared. Earth is 9.8. "
          + "Use 0 for a top-down game and a negative number to fall up.")
  public double GravityY() {
    return gravityY;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "9.8")
  @SimpleProperty
  public void GravityY(double g) {
    gravityY = g;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Sideways gravity, in meters per second squared. Positive pulls right, "
          + "like wind.")
  public double GravityX() {
    return gravityX;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_FLOAT, defaultValue = "0")
  @SimpleProperty
  public void GravityX(double g) {
    gravityX = g;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "How many pixels make one meter. Bigger numbers make everything fall faster "
          + "on screen.")
  public double PixelsPerMeter() {
    return pixelsPerMeter;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_FLOAT,
      defaultValue = "50")
  @SimpleProperty
  public void PixelsPerMeter(double ppm) {
    pixelsPerMeter = ppm > 0 ? ppm : 50;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "When true, bodies stay inside the Canvas and bounce off its edges.")
  public boolean SolidEdges() {
    return solidEdges;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty
  public void SolidEdges(boolean solid) {
    solidEdges = solid;
  }

  // ---- methods ----

  @SimpleFunction(description = "Adds a Ball or ImageSprite to the world. Body type is "
      + "\"dynamic\" (falls and gets pushed), \"static\" (never moves, for floors and walls) or "
      + "\"kinematic\" (moves only by its velocity, for moving platforms).")
  public void AddBody(Sprite sprite, String bodyType) {
    if (sprite == null) {
      return;
    }
    Body b = bodies.get(sprite);
    if (b == null) {
      b = new Body(sprite);
      bodies.put(sprite, b);
    }
    String t = bodyType == null ? "" : bodyType.trim().toLowerCase();
    b.type = t.startsWith("s") ? STATIC : t.startsWith("k") ? KINEMATIC : DYNAMIC;
    b.setMass(b.mass);
    if (b.type != KINEMATIC) {
      b.vx = 0;
      b.vy = 0;
    }
    // The sprite's own Speed would fight the physics.
    sprite.Speed(0);
  }

  @SimpleFunction(description = "Takes a sprite out of the world. It stays where it is.")
  public void RemoveBody(Sprite sprite) {
    bodies.remove(sprite);
  }

  @SimpleFunction(description = "Removes every body from the world.")
  public void Clear() {
    bodies.clear();
    contacts.clear();
    tileContacts.clear();
  }

  @SimpleFunction(description = "Adds a TileMap to the world. Its solid tiles become floors and "
      + "walls, and TileTouched tells you when a body touches any tile, such as a coin.")
  public void AddTileMap(TileMap tileMap) {
    if (tileMap == null) {
      return;
    }
    for (MapInfo m : maps) {
      if (m.map == tileMap) {
        return;
      }
    }
    maps.add(new MapInfo(tileMap));
  }

  @SimpleFunction(description = "Takes a TileMap out of the world.")
  public void RemoveTileMap(TileMap tileMap) {
    for (int i = maps.size() - 1; i >= 0; i--) {
      if (maps.get(i).map == tileMap) {
        maps.remove(i);
      }
    }
  }

  @SimpleFunction(description = "Sets how heavy a body is, in kilograms. Heavy bodies push "
      + "light ones. The default is 1.")
  public void SetMass(Sprite sprite, double mass) {
    Body b = bodies.get(sprite);
    if (b != null) {
      b.setMass(mass);
    }
  }

  @SimpleFunction(description = "Sets how much a body bounces, from 0 (no bounce) to 1 "
      + "(bounces back at full speed). The default is 0.3.")
  public void SetBounciness(Sprite sprite, double bounciness) {
    Body b = bodies.get(sprite);
    if (b != null) {
      b.bounciness = clamp(bounciness, 0, 1);
    }
  }

  @SimpleFunction(description = "Sets how much a body slows down when it slides on another, "
      + "from 0 (ice) to 1 (rubber). The default is 0.2.")
  public void SetFriction(Sprite sprite, double friction) {
    Body b = bodies.get(sprite);
    if (b != null) {
      b.friction = clamp(friction, 0, 1);
    }
  }

  @SimpleFunction(description = "Sets the collision box of a body. Shape is \"box\" or "
      + "\"circle\". Width and height are in pixels; use 0 to take the sprite's size. The "
      + "offsets move the box from the center of the sprite.")
  public void SetCollisionBox(Sprite sprite, String shape, double width, double height,
      double offsetX, double offsetY) {
    Body b = bodies.get(sprite);
    if (b == null) {
      return;
    }
    b.circle = shape != null && shape.trim().toLowerCase().startsWith("c");
    b.boxW = width > 0 ? width : -1;
    b.boxH = height > 0 ? height : -1;
    b.offX = offsetX;
    b.offY = offsetY;
  }

  @SimpleFunction(description = "Sets the velocity of a body in pixels per second. "
      + "Positive X goes right and positive Y goes down.")
  public void SetVelocity(Sprite sprite, double vx, double vy) {
    Body b = bodies.get(sprite);
    if (b != null) {
      b.vx = vx;
      b.vy = vy;
    }
  }

  @SimpleFunction(description = "Gives a body a push, for example a jump. The change in "
      + "velocity is the push divided by the mass.")
  public void ApplyImpulse(Sprite sprite, double x, double y) {
    Body b = bodies.get(sprite);
    if (b != null && b.type == DYNAMIC) {
      b.vx += x * b.invMass;
      b.vy += y * b.invMass;
    }
  }

  @SimpleFunction(description = "The horizontal velocity of a body, in pixels per second.")
  public double VelocityX(Sprite sprite) {
    Body b = bodies.get(sprite);
    return b == null ? 0 : b.vx;
  }

  @SimpleFunction(description = "The vertical velocity of a body, in pixels per second.")
  public double VelocityY(Sprite sprite) {
    Body b = bodies.get(sprite);
    return b == null ? 0 : b.vy;
  }

  @SimpleFunction(description = "True when a body is standing on something, such as a floor "
      + "or the bottom edge. Useful to allow a jump only from the ground.")
  public boolean IsOnGround(Sprite sprite) {
    Body b = bodies.get(sprite);
    return b != null && b.onGround;
  }

  @SimpleFunction(description = "True when the sprite has been added to the world.")
  public boolean HasBody(Sprite sprite) {
    return bodies.containsKey(sprite);
  }

  // ---- events ----

  @SimpleEvent(description = "Two bodies started touching.")
  public void Collision(Sprite spriteA, Sprite spriteB) {
    EventDispatcher.dispatchEvent(this, "Collision", spriteA, spriteB);
  }

  @SimpleEvent(description = "A body started touching a tile of a TileMap. Tile is the "
      + "character of the tile; column and row start at 1. Use SetTile to remove a coin.")
  public void TileTouched(Sprite sprite, TileMap tileMap, String tile, int column, int row) {
    EventDispatcher.dispatchEvent(this, "TileTouched", sprite, tileMap, tile, column, row);
  }

  @SimpleEvent(description = "A body touched an edge of the Canvas. Edge is 1 for the top, "
      + "-1 for the bottom, 3 for the right and -3 for the left.")
  public void HitEdge(Sprite sprite, int edge) {
    EventDispatcher.dispatchEvent(this, "HitEdge", sprite, edge);
  }

  // ---- simulation ----

  private static double clamp(double v, double lo, double hi) {
    return v < lo ? lo : v > hi ? hi : v;
  }

  private static String key(Body a, Body b) {
    int ha = System.identityHashCode(a.sprite);
    int hb = System.identityHashCode(b.sprite);
    return ha < hb ? ha + ":" + hb : hb + ":" + ha;
  }

  private void step(double dt) {
    List<Body> list = new ArrayList<Body>(bodies.values());
    double gx = gravityX * pixelsPerMeter;
    double gy = gravityY * pixelsPerMeter;
    for (Body b : list) {
      b.onGround = false;
      if (b.type == STATIC) {
        continue;
      }
      if (b.type == DYNAMIC) {
        b.vx += gx * dt;
        b.vy += gy * dt;
      }
      b.moveBy(b.vx * dt, b.vy * dt);
    }

    Set<String> now = new HashSet<String>();
    List<Body[]> started = new ArrayList<Body[]>();
    for (int i = 0; i < list.size(); i++) {
      Body a = list.get(i);
      for (int j = i + 1; j < list.size(); j++) {
        Body b = list.get(j);
        if (a.invMass == 0 && b.invMass == 0) {
          continue;
        }
        if (!a.sprite.Visible() || !b.sprite.Visible() || a.sprite.canvas != b.sprite.canvas) {
          continue;
        }
        if (resolve(a, b)) {
          String k = key(a, b);
          now.add(k);
          if (!contacts.contains(k)) {
            started.add(new Body[] {a, b});
          }
        }
      }
    }
    contacts.clear();
    contacts.addAll(now);

    List<Object[]> tiles = new ArrayList<Object[]>();
    if (!maps.isEmpty()) {
      Set<String> nowTiles = new HashSet<String>();
      for (MapInfo m : maps) {
        m.refresh();
      }
      for (Body b : list) {
        if (b.type == STATIC || !b.sprite.Visible()) {
          continue;
        }
        for (MapInfo m : maps) {
          if (m.map.canvas() != b.sprite.canvas) {
            continue;
          }
          collideWithMap(b, m);
          touchTiles(b, m, nowTiles, tiles);
        }
      }
      tileContacts.clear();
      tileContacts.addAll(nowTiles);
    }

    List<Object[]> edges = new ArrayList<Object[]>();
    if (solidEdges) {
      for (Body b : list) {
        if (b.type == STATIC) {
          continue;
        }
        int edge = edgeOf(b);
        if (edge != 0) {
          edges.add(new Object[] {b.sprite, edge});
        }
      }
    }
    for (Body[] p : started) {
      Collision(p[0].sprite, p[1].sprite);
    }
    for (Object[] e : edges) {
      HitEdge((Sprite) e[0], (Integer) e[1]);
    }
    for (Object[] t : tiles) {
      TileTouched((Sprite) t[0], (TileMap) t[1], (String) t[2], (Integer) t[3], (Integer) t[4]);
    }
  }

  private void collideWithMap(Body b, MapInfo m) {
    double hw = (b.circle ? b.r() : b.w() / 2) + 1;
    double hh = (b.circle ? b.r() : b.h() / 2) + 1;
    double left = b.cx() - hw, right = b.cx() + hw, top = b.cy() - hh, bottom = b.cy() + hh;
    for (double[] r : m.rects) {
      if (r[0] > right || r[0] + r[2] < left || r[1] > bottom || r[1] + r[3] < top) {
        continue;
      }
      tileBody.x = r[0];
      tileBody.y = r[1];
      tileBody.tw = r[2];
      tileBody.th = r[3];
      tileBody.onGround = false;
      resolve(b, tileBody);
    }
  }

  private void touchTiles(Body b, MapInfo m, Set<String> nowTiles, List<Object[]> out) {
    int ts = m.map.tileSize();
    double hw = (b.circle ? b.r() : b.w() / 2) + 1;
    double hh = (b.circle ? b.r() : b.h() / 2) + 1;
    int x0 = (int) Math.floor((b.cx() - hw) / ts);
    int x1 = (int) Math.floor((b.cx() + hw) / ts);
    int y0 = (int) Math.floor((b.cy() - hh) / ts);
    int y1 = (int) Math.floor((b.cy() + hh) / ts);
    int sid = System.identityHashCode(b.sprite);
    int mid = System.identityHashCode(m.map);
    for (int y = y0; y <= y1; y++) {
      for (int x = x0; x <= x1; x++) {
        char c = m.map.charAt(x, y);
        if (m.map.isEmpty(c)) {
          continue;
        }
        String k = sid + ":" + mid + ":" + x + ":" + y + ":" + c;
        nowTiles.add(k);
        if (!tileContacts.contains(k)) {
          out.add(new Object[] {b.sprite, m.map, String.valueOf(c), x + 1, y + 1});
        }
      }
    }
  }

  /** Keeps a body inside its canvas. Returns the edge it hit hard enough, or 0. */
  private int edgeOf(Body b) {
    double cw = b.sprite.canvas.worldWidth();
    double ch = b.sprite.canvas.worldHeight();
    if (cw <= 0 || ch <= 0) {
      return 0;
    }
    double hw = b.circle ? b.r() : b.w() / 2;
    double hh = b.circle ? b.r() : b.h() / 2;
    double cx = b.cx(), cy = b.cy();
    int hit = 0;
    double e = b.bounciness;
    if (cx - hw < 0) {
      b.moveBy(hw - cx, 0);
      if (b.vx < 0) { hit = b.vx < -20 ? -3 : hit; b.vx = -b.vx * e; b.vy *= 1 - b.friction * 0.1; }
    } else if (cx + hw > cw) {
      b.moveBy(cw - (cx + hw), 0);
      if (b.vx > 0) { hit = b.vx > 20 ? 3 : hit; b.vx = -b.vx * e; b.vy *= 1 - b.friction * 0.1; }
    }
    if (cy - hh < 0) {
      b.moveBy(0, hh - cy);
      if (b.vy < 0) { hit = b.vy < -20 ? 1 : hit; b.vy = -b.vy * e; b.vx *= 1 - b.friction * 0.1; }
    } else if (cy + hh > ch) {
      b.moveBy(0, ch - (cy + hh));
      b.onGround = true;
      if (b.vy > 0) {
        hit = b.vy > 20 ? -1 : hit;
        b.vy = b.vy * e > 15 ? -b.vy * e : 0;
        b.vx *= 1 - b.friction * 0.1;
      }
    }
    return hit;
  }

  /** Finds and fixes the overlap of two bodies. Returns true when they touch. */
  private boolean resolve(Body a, Body b) {
    double ax = a.cx(), ay = a.cy(), bx = b.cx(), by = b.cy();
    double nx, ny, pen;
    if (a.circle && b.circle) {
      double dx = bx - ax, dy = by - ay;
      double rs = a.r() + b.r();
      double d2 = dx * dx + dy * dy;
      if (d2 >= rs * rs) {
        return false;
      }
      double d = Math.sqrt(d2);
      if (d < 1e-6) {
        nx = 0; ny = 1; pen = rs;
      } else {
        nx = dx / d; ny = dy / d; pen = rs - d;
      }
    } else if (!a.circle && !b.circle) {
      double ox = (a.w() + b.w()) / 2 - Math.abs(bx - ax);
      double oy = (a.h() + b.h()) / 2 - Math.abs(by - ay);
      if (ox <= 0 || oy <= 0) {
        return false;
      }
      if (ox < oy) {
        nx = bx >= ax ? 1 : -1; ny = 0; pen = ox;
      } else {
        nx = 0; ny = by >= ay ? 1 : -1; pen = oy;
      }
    } else {
      boolean flip = !a.circle;          // make "c" the circle and "q" the box
      Body c = flip ? b : a, q = flip ? a : b;
      double cx = c.cx(), cy = c.cy(), qx = q.cx(), qy = q.cy();
      double hw = q.w() / 2, hh = q.h() / 2;
      double px = clamp(cx, qx - hw, qx + hw);
      double py = clamp(cy, qy - hh, qy + hh);
      double dx = cx - px, dy = cy - py;
      double d2 = dx * dx + dy * dy;
      double r = c.r();
      if (d2 > r * r) {
        return false;
      }
      double nqx, nqy;                    // normal from box to circle
      if (d2 > 1e-9) {
        double d = Math.sqrt(d2);
        nqx = dx / d; nqy = dy / d; pen = r - d;
      } else {                           // center inside the box
        double left = cx - (qx - hw), right = qx + hw - cx;
        double top = cy - (qy - hh), bottom = qy + hh - cy;
        double m = Math.min(Math.min(left, right), Math.min(top, bottom));
        if (m == left) { nqx = -1; nqy = 0; } else if (m == right) { nqx = 1; nqy = 0; }
        else if (m == top) { nqx = 0; nqy = -1; } else { nqx = 0; nqy = 1; }
        pen = r + m;
      }
      // Normal from a to b.
      if (flip) { nx = nqx; ny = nqy; } else { nx = -nqx; ny = -nqy; }
    }

    double inv = a.invMass + b.invMass;
    if (ny > 0.5) {
      a.onGround = true;                 // b is under a
    } else if (ny < -0.5) {
      b.onGround = true;
    }
    if (inv == 0) {
      return true;
    }
    // Push apart.
    double corr = Math.max(pen - SLOP, 0) / inv * CORRECTION;
    a.moveBy(-nx * corr * a.invMass, -ny * corr * a.invMass);
    b.moveBy(nx * corr * b.invMass, ny * corr * b.invMass);

    // Bounce.
    double rvx = b.vx - a.vx, rvy = b.vy - a.vy;
    double vn = rvx * nx + rvy * ny;
    if (vn > 0) {
      return true;
    }
    double e = Math.min(a.bounciness, b.bounciness);
    if (-vn < 30) {
      e = 0;                             // resting contact, no jitter
    }
    double j = -(1 + e) * vn / inv;
    a.vx -= j * nx * a.invMass; a.vy -= j * ny * a.invMass;
    b.vx += j * nx * b.invMass; b.vy += j * ny * b.invMass;

    // Friction.
    rvx = b.vx - a.vx; rvy = b.vy - a.vy;
    double tx = rvx - (rvx * nx + rvy * ny) * nx;
    double ty = rvy - (rvx * nx + rvy * ny) * ny;
    double tl = Math.sqrt(tx * tx + ty * ty);
    if (tl > 1e-6) {
      tx /= tl; ty /= tl;
      double jt = -(rvx * tx + rvy * ty) / inv;
      double mu = Math.sqrt(a.friction * b.friction);
      jt = clamp(jt, -j * mu, j * mu);
      a.vx -= jt * tx * a.invMass; a.vy -= jt * ty * a.invMass;
      b.vx += jt * tx * b.invMass; b.vy += jt * ty * b.invMass;
    }
    return true;
  }
}
