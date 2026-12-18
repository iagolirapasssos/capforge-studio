// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.editor.designer.DesignerEditor;
import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.appinventor.client.editor.simple.palette.SimplePaletteItem;
import com.google.appinventor.client.widgets.dnd.DragSource;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidProjectNode;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.common.collect.Sets;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.Element;
import com.google.gwt.json.client.JSONArray;
import com.google.gwt.json.client.JSONBoolean;
import com.google.gwt.json.client.JSONNumber;
import com.google.gwt.json.client.JSONObject;
import com.google.gwt.json.client.JSONString;
import com.google.gwt.json.client.JSONValue;
import com.google.gwt.json.client.JSONParser;
import com.google.gwt.user.client.DOM;
import com.google.gwt.user.client.ui.AbsolutePanel;

import java.util.Collections;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Mock Canvas component.
 *
 */
public final class MockCanvas extends MockContainer {

  /**
   * Component type name.
   */
  public static final String TYPE = "Canvas";

  public static final Set<String> ACCEPTABLE_TYPES = Collections.unmodifiableSet(Sets.newHashSet(MockBall.TYPE, MockImageSprite.TYPE));

  // UI components
  private final AbsolutePanel canvasWidget;

  /**
   * Creates a new MockCanvas component.
   *
   * @param editor editor of source file the component belongs to
   */
  public MockCanvas(SimpleEditor editor) {
    super(editor, TYPE, images.canvas(), new MockCanvasLayout());

    rootPanel.setHeight("100%");

    canvasWidget = new AbsolutePanel();
    canvasWidget.setStylePrimaryName("ode-SimpleMockContainer");
    canvasWidget.add(rootPanel);

    // Layer for the tiles of the TileMaps that draw on this canvas, under the sprites.
    tileLayer = createTileLayer();
    canvasWidget.getElement().insertBefore(tileLayer, rootPanel.getElement());
    // Button that opens the game editor.
    Element button = createGameEditorButton(this);
    canvasWidget.getElement().appendChild(button);

    initComponent(canvasWidget);
  }

  private final Element tileLayer;

  private static final String[] SPRITE_PROPS = {"X", "Y", "Width", "Height", "Picture",
      "Costumes", "CostumeInterval", "CostumesPlaying", "FlipHorizontal", "Z", "Visible"};
  private static final String[] TILEMAP_PROPS = {"TileSize", "Tiles", "SolidTiles", "Map",
      "Visible"};
  private static final String[] PARALLAX_PROPS = {"Picture", "ScrollFactor", "ScrollFactorY",
      "Top", "Height", "RepeatX", "RepeatY", "DriftSpeed", "Opacity", "Visible"};
  private static final String[] CANVAS_PROPS = {"BackgroundColor", "BackgroundImage",
      "WorldWidth", "WorldHeight"};

  private static native Element createTileLayer() /*-{
    var c = $doc.createElement('canvas');
    c.className = 'cf-tile-layer';
    c.style.cssText = 'position:absolute;left:0;top:0;pointer-events:none;';
    c.width = 0;
    c.height = 0;
    return c;
  }-*/;

  private static native Element createGameEditorButton(MockCanvas canvas) /*-{
    var b = $doc.createElement('button');
    b.type = 'button';
    b.className = 'cf-game-editor-btn';
    var label = 'Game editor';
    try {
      if ($wnd.CapForgeGameEditor && $wnd.CapForgeGameEditor.label) {
        label = $wnd.CapForgeGameEditor.label();
      }
    } catch (e) {}
    b.title = label;
    b.setAttribute('aria-label', label);
    b.innerHTML = '<span style="font-family:\'Material Symbols Rounded\';font-size:20px;' +
        'line-height:1;font-feature-settings:\'liga\';">sports_esports</span>';
    b.style.cssText = 'position:absolute;top:6px;right:6px;z-index:5;border:0;' +
        'border-radius:10px;padding:4px 6px;cursor:pointer;background:rgba(32,33,36,.78);' +
        'color:#fff;display:flex;align-items:center;box-shadow:0 2px 6px rgba(0,0,0,.25);';
    var stop = function(e) { e.stopPropagation(); };
    b.addEventListener('mousedown', stop);
    b.addEventListener('pointerdown', stop);
    b.addEventListener('touchstart', stop);
    b.addEventListener('dblclick', stop);
    b.addEventListener('click', function(e) {
      e.stopPropagation();
      e.preventDefault();
      canvas.@com.google.appinventor.client.editor.simple.components.MockCanvas::openGameEditor()();
    });
    return b;
  }-*/;

  /**
   * Repaints the tiles of every canvas in the editor. TileMaps call this when they change.
   */
  public static void refreshAllTiles(final SimpleEditor editor) {
    if (editor == null) {
      return;
    }
    Scheduler.get().scheduleFixedDelay(new Scheduler.RepeatingCommand() {
      private int tries = 0;
      @Override
      public boolean execute() {
        if (!editor.isLoadComplete() && tries++ < 40) {
          return true;
        }
        for (MockComponent c : editor.getComponents().values()) {
          if (c instanceof MockCanvas) {
            ((MockCanvas) c).refreshTiles();
          }
        }
        return false;
      }
    }, 50);
  }

  private String assetUrl(String name) {
    String url = convertImagePropertyValueToUrl(name == null ? "" : name.trim());
    return url == null ? "" : url;
  }

  private List<MockComponent> myTileMaps() {
    List<MockComponent> maps = new ArrayList<MockComponent>();
    for (MockComponent c : editor.getComponents().values()) {
      if (c instanceof MockTileMap && c.hasProperty("Canvas")
          && getName().equals(c.getPropertyValue("Canvas"))) {
        maps.add(c);
      }
    }
    return maps;
  }

  private List<MockComponent> myParallaxLayers() {
    List<MockComponent> layers = new ArrayList<MockComponent>();
    for (MockComponent c : editor.getComponents().values()) {
      if (c instanceof MockParallaxLayer && c.hasProperty("Canvas")
          && getName().equals(c.getPropertyValue("Canvas"))) {
        layers.add(c);
      }
    }
    return layers;
  }

  /** Builds the tile data (with image urls resolved) for the drawing code. */
  private JSONArray tileData() {
    JSONArray arr = new JSONArray();
    for (MockComponent layer : myParallaxLayers()) {
      JSONObject o = propsOf(layer, PARALLAX_PROPS);
      o.put("kind", new JSONString("parallax"));
      o.put("url", new JSONString(assetUrl(layer.getPropertyValue("Picture"))));
      arr.set(arr.size(), o);
    }
    for (MockComponent map : myTileMaps()) {
      JSONObject o = new JSONObject();
      for (String p : TILEMAP_PROPS) {
        o.put(p, new JSONString(map.hasProperty(p) ? map.getPropertyValue(p) : ""));
      }
      JSONObject urls = new JSONObject();
      for (String entry : map.getPropertyValue("Tiles").split("[;\\n]")) {
        int eq = entry.indexOf('=');
        if (eq > 0) {
          String v = entry.substring(eq + 1).trim();
          if (!v.startsWith("#")) {
            urls.put(v, new JSONString(assetUrl(v)));
          }
        }
      }
      o.put("urls", urls);
      arr.set(arr.size(), o);
    }
    return arr;
  }

  /** Repaints the tile layer of this canvas. */
  public void refreshTiles() {
    try {
      drawTiles(tileLayer, canvasWidget.getOffsetWidth(), canvasWidget.getOffsetHeight(),
          tileData().toString());
    } catch (Exception e) {
      // A broken map must never break the designer.
    }
  }

  private static native void drawTiles(Element layer, int w, int h, String json) /*-{
    var ed = $wnd.CapForgeGameEditor;
    if (ed && ed.drawTiles) {
      try { ed.drawTiles(layer, w, h, JSON.parse(json)); } catch (e) {}
    }
  }-*/;

  private JSONObject propsOf(MockComponent c, String[] names) {
    JSONObject o = new JSONObject();
    for (String p : names) {
      if (c.hasProperty(p)) {
        o.put(p, new JSONString(c.getPropertyValue(p)));
      }
    }
    return o;
  }

  /** Opens the game editor with the state of this canvas, its sprites and tile maps. */
  void openGameEditor() {
    JSONObject state = new JSONObject();
    state.put("projectId", new JSONString(String.valueOf(editor.getProjectId())));
    JSONObject canvas = new JSONObject();
    canvas.put("name", new JSONString(getName()));
    canvas.put("width", new JSONNumber(canvasWidget.getOffsetWidth()));
    canvas.put("height", new JSONNumber(canvasWidget.getOffsetHeight()));
    canvas.put("props", propsOf(this, CANVAS_PROPS));
    state.put("canvas", canvas);
    JSONArray sprites = new JSONArray();
    for (MockComponent c : children) {
      JSONObject o = new JSONObject();
      o.put("name", new JSONString(c.getName()));
      o.put("type", new JSONString(c.getType()));
      o.put("props", propsOf(c, SPRITE_PROPS));
      sprites.set(sprites.size(), o);
    }
    state.put("sprites", sprites);
    JSONArray maps = new JSONArray();
    for (MockComponent c : myTileMaps()) {
      JSONObject o = new JSONObject();
      o.put("name", new JSONString(c.getName()));
      o.put("props", propsOf(c, TILEMAP_PROPS));
      maps.set(maps.size(), o);
    }
    state.put("tilemaps", maps);
    JSONArray layers = new JSONArray();
    for (MockComponent c : myParallaxLayers()) {
      JSONObject o = new JSONObject();
      o.put("name", new JSONString(c.getName()));
      o.put("props", propsOf(c, PARALLAX_PROPS));
      layers.set(layers.size(), o);
    }
    state.put("parallax", layers);
    JSONArray assets = new JSONArray();
    Project project = Ode.getInstance().getProjectManager().getProject(editor.getProjectId());
    if (project != null) {
      for (ProjectNode asset :
          ((YoungAndroidProjectNode) project.getRootNode()).getAssetsFolder().getChildren()) {
        JSONObject a = new JSONObject();
        a.put("name", new JSONString(asset.getName()));
        a.put("url", new JSONString(
            StorageUtil.getFileUrl(asset.getProjectId(), asset.getFileId())));
        assets.set(assets.size(), a);
      }
    }
    state.put("assets", assets);
    JSONArray names = new JSONArray();
    for (String n : editor.getComponents().keySet()) {
      names.set(names.size(), new JSONString(n));
    }
    state.put("names", names);
    openNative(this, state.toString());
  }

  private static native void openNative(MockCanvas canvas, String json) /*-{
    var ed = $wnd.CapForgeGameEditor;
    if (!ed || !ed.open) {
      $wnd.alert('Game editor not loaded');
      return;
    }
    ed.open(JSON.parse(json), function(result) {
      canvas.@com.google.appinventor.client.editor.simple.components.MockCanvas::applyGameEditor(Ljava/lang/String;)(JSON.stringify(result));
    }, function() {
      return canvas.@com.google.appinventor.client.editor.simple.components.MockCanvas::refreshAssetsJson()();
    });
  }-*/;

  /** Returns the current asset list, so the editor sees images uploaded while it is open. */
  String refreshAssetsJson() {
    JSONArray assets = new JSONArray();
    Project project = Ode.getInstance().getProjectManager().getProject(editor.getProjectId());
    if (project != null) {
      for (ProjectNode asset :
          ((YoungAndroidProjectNode) project.getRootNode()).getAssetsFolder().getChildren()) {
        JSONObject a = new JSONObject();
        a.put("name", new JSONString(asset.getName()));
        a.put("url", new JSONString(
            StorageUtil.getFileUrl(asset.getProjectId(), asset.getFileId())));
        assets.set(assets.size(), a);
      }
    }
    return assets.toString();
  }

  private static String str(JSONValue v) {
    if (v == null) {
      return null;
    }
    if (v.isString() != null) {
      return v.isString().stringValue();
    }
    if (v.isNumber() != null) {
      double d = v.isNumber().doubleValue();
      return d == Math.floor(d) && Math.abs(d) < 1e12 ? String.valueOf((long) d)
          : String.valueOf(d);
    }
    if (v.isBoolean() != null) {
      return v.isBoolean().booleanValue() ? "True" : "False";
    }
    return null;
  }

  private static void applyProps(MockComponent c, JSONObject props) {
    if (props == null) {
      return;
    }
    for (String key : props.keySet()) {
      String value = str(props.get(key));
      if (value != null && c.hasProperty(key) && !value.equals(c.getPropertyValue(key))) {
        c.changeProperty(key, value);
      }
    }
  }

  private static JSONObject pasteJson(String type, String name, JSONObject props) {
    JSONObject o = new JSONObject();
    o.put("$Type", new JSONString(type));
    o.put("$Name", new JSONString(name));
    if (props != null) {
      for (String key : props.keySet()) {
        String value = str(props.get(key));
        if (value != null) {
          o.put(key, new JSONString(value));
        }
      }
    }
    return o;
  }

  /** Applies what the game editor returned to the designer. */
  void applyGameEditor(String json) {
    JSONObject result = JSONParser.parseStrict(json).isObject();
    if (result == null) {
      return;
    }
    Map<String, MockComponent> all = editor.getComponents();
    if (result.get("canvas") != null && result.get("canvas").isObject() != null) {
      applyProps(this, result.get("canvas").isObject());
    }
    if (result.get("removed") != null && result.get("removed").isArray() != null) {
      JSONArray removed = result.get("removed").isArray();
      for (int i = 0; i < removed.size(); i++) {
        MockComponent c = all.get(str(removed.get(i)));
        if (c != null && c != this && !c.isForm()) {
          c.delete();
        }
      }
    }
    DesignerEditor<?, ?, ?, ?, ?> designer = editor instanceof DesignerEditor
        ? (DesignerEditor<?, ?, ?, ?, ?>) editor : null;
    applyList(result.get("sprites"), designer, this, null, null);
    applyList(result.get("tilemaps"), designer, getForm(), getName(), MockTileMap.TYPE);
    applyList(result.get("parallax"), designer, getForm(), getName(), MockParallaxLayer.TYPE);
    applyList(result.get("sounds"), designer, getForm(), null, null);
    refreshTiles();
    refreshForm();
  }

  private void applyList(JSONValue list, DesignerEditor<?, ?, ?, ?, ?> designer,
      MockContainer target, String canvasName, String canvasType) {
    if (list == null || list.isArray() == null) {
      return;
    }
    JSONArray arr = list.isArray();
    JSONArray toPaste = new JSONArray();
    for (int i = 0; i < arr.size(); i++) {
      JSONObject item = arr.get(i).isObject();
      if (item == null) {
        continue;
      }
      String name = str(item.get("name"));
      JSONObject props = item.get("props") == null ? null : item.get("props").isObject();
      MockComponent existing = name == null ? null : editor.getComponents().get(name);
      if (existing != null) {
        applyProps(existing, props);
      } else if (name != null && designer != null) {
        String type = canvasType != null ? canvasType
            : (item.get("type") == null ? MockImageSprite.TYPE : str(item.get("type")));
        JSONObject p = pasteJson(type, name, props);
        if (canvasName != null) {
          p.put("Canvas", new JSONString(canvasName));
        }
        toPaste.set(toPaste.size(), p);
      }
    }
    if (toPaste.size() > 0 && designer != null) {
      designer.pasteComponentsInto(toPaste.toString(), target);
    }
  }

  @Override
  protected boolean acceptableSource(DragSource source) {
    MockComponent component = null;
    if (source instanceof MockComponent) {
      component = (MockComponent) source;
    } else if (source instanceof SimplePaletteItem) {
      component = (MockComponent) source.getDragWidget();
    }
    if (component instanceof MockSprite) {
      return true;
    }
    return false;
  }

  @Override
  public boolean willAcceptComponentType(String type) {
    return ACCEPTABLE_TYPES.contains(type);
  }

  /*
   * Sets the canvas's BackgroundColor property to a new value.
   */
  private void setBackgroundColorProperty(String text) {
    if (MockComponentsUtil.isDefaultColor(text)) {
      text = "&HFFFFFFFF";  // white
    }
    MockComponentsUtil.setWidgetBackgroundColor(canvasWidget, text);
  }

  /**
   * Sets the canvas's BackgroundImage property to a new value.
   */
  private void setBackgroundImageProperty(String text) {
    String url = convertImagePropertyValueToUrl(text);

    // We tell the layout (which is a MockCanvasLayout) that there is (or is not) a background
    // image so it can adjust the "layout width/height". The "layout width/height" is used when the
    // preferred width/height of a MockContainer is requested. See MockContainer.getPreferredWidth
    // and getPreferredHeight, as well as MockLayout.getPreferredWidth and getPreferredHeight.
    if (url == null) {
      // text was not recognized as an asset.
      ((MockCanvasLayout) layout).setBackgroundImageUrl("");
      url = "static/images/canvas.png";
      // We set the background image of the canvasWidget so it displays the image. We do it inside
      // the if because we need to override the background-size property only for this case
      MockComponentsUtil.setWidgetBackgroundImage(this, canvasWidget, url);
      DOM.setStyleAttribute(canvasWidget.getElement(), "backgroundSize", "");
    } else {
      ((MockCanvasLayout) layout).setBackgroundImageUrl(url);
      // We set the background image of the canvasWidget so it displays the image.
      MockComponentsUtil.setWidgetBackgroundImage(this, canvasWidget, url);
    }
  }

  private static class MockSpriteWithCoordinates {
    final MockComponent mockComponent;
    final int left;
    final int top;

    MockSpriteWithCoordinates(MockComponent mockComponent, int left, int top) {
      this.mockComponent = mockComponent;
      this.left = left;
      this.top = top;
    }
  }

  /**
   * <p>Sorts the children of {@link #rootPanel} such that sprites are
   * earlier than ones that may be drawn over them.  Specifically, sprites
   * are sorted first on Z property, then on their order in the designer's
   * component tree.  The latter is to make the behavior the same as
   * before Z layers were added.</p>
   */
  private void sortSprites() {
    // Create a temporary set for the existing sprites.
    SortedSet<MockSpriteWithCoordinates> sprites =
        new TreeSet<MockSpriteWithCoordinates>(
            new Comparator<MockSpriteWithCoordinates>() {
              @Override
              public int compare(MockSpriteWithCoordinates s1,
                                 MockSpriteWithCoordinates s2) {
                double z1 = getZProperty(s1.mockComponent);
                double z2 = getZProperty(s2.mockComponent);
                if (z1 != z2) {
                  return (int) Math.signum(z1 - z2);
                } else {
                  // Both sprites have the same Z property value,
                  // so put first whichever one is earlier in the
                  // component tree.
                  return Integer.signum(children.indexOf(s1.mockComponent) -
                                        children.indexOf(s2.mockComponent));
                }
              }
            });

    // Remove all sprites from the container's list, transferring them to our
    // temporary set.
    while (rootPanel.getWidgetCount() > 0) {
      MockComponent sprite = (MockComponent) rootPanel.getWidget(0);
      sprites.add(new MockSpriteWithCoordinates(
          sprite,
          rootPanel.getWidgetLeft(sprite),
          rootPanel.getWidgetTop(sprite)));
      rootPanel.remove(sprite);
    }

    // Add them into the rootPanel in proper order.
    for (MockSpriteWithCoordinates sprite : sprites) {
      rootPanel.add(sprite.mockComponent, sprite.left, sprite.top);
    }
  }

  /**
   * <p>Reorders the children in {@link #rootPanel} so they are sorted by
   * Z layer value without changing their order in the component tree.
   * We assume that the list is already in the correct order except for
   * the changed sprite.</p>
   *
   * @param changedSprite the sprite whose Z layer value has changed; it
   *                      should already be a child of {@link #rootPanel}
   */
  void reorderComponents(MockSprite changedSprite) {
    // Since it has already been added to rootPanel, we do not need to pass it,
    // just to re-sort the list of rootPanel's children.
    sortSprites();

    // Redraw.
    refreshForm();
  }

  private static double getZProperty(MockComponent sprite) {
    try {
      return Double.parseDouble(
          sprite.getPropertyValue(MockSprite.PROPERTY_NAME_Z));
    } catch (NumberFormatException e) {
      return MockSprite.DEFAULT_Z_LAYER;
    }
  }

  // PropertyChangeListener implementation

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);

    // Apply changed properties to the mock component
    if (propertyName.equals(PROPERTY_NAME_BACKGROUNDCOLOR)) {
      setBackgroundColorProperty(newValue);
    } else if (propertyName.equals(PROPERTY_NAME_BACKGROUNDIMAGE)) {
      setBackgroundImageProperty(newValue);
      refreshForm();
    } else if (propertyName.equals("Width") || propertyName.equals("Height")
        || propertyName.equals("WorldWidth") || propertyName.equals("WorldHeight")) {
      refreshAllTiles(editor);
    }
  }

  @Override
  protected void onAttach() {
    super.onAttach();
    refreshAllTiles(editor);
  }
}
