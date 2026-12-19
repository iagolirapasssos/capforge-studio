// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Based on the EnhancedDB extension by Francisco Iago Lira Passos.
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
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
import com.google.appinventor.components.runtime.util.JsonUtil;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A database on the phone, like TinyDB, with tables, JSON export and import, and SQLite
 * underneath, for apps that keep a lot of data.
 */
@DesignerComponent(version = YaVersion.ENHANCEDDB_COMPONENT_VERSION,
    description = "A database on the phone, like TinyDB but with tables, made for a lot of "
        + "data. Each table keeps tags and values; values can be numbers, texts, lists or "
        + "dictionaries. It can export a table as JSON and import it back. Nothing goes to the "
        + "internet.",
    category = ComponentCategory.STORAGE,
    nonVisible = true,
    iconName = "images/enhancedDB.svg")
@SimpleObject
public class EnhancedDB extends AndroidNonvisibleComponent implements OnDestroyListener {
  private static final String LOG_TAG = "EnhancedDB";
  private static final Pattern NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,63}");
  private static final Pattern FILE = Pattern.compile("[A-Za-z0-9_.-]{1,80}");

  private String databaseName = "EnhancedDB";
  private String table = "data";
  private SQLiteOpenHelper helper;
  private SQLiteDatabase db;

  public EnhancedDB(ComponentContainer container) {
    super(container.$form());
    form.registerForOnDestroy(this);
  }

  // ------------------------------------------------------------ Database

  private void close() {
    if (helper != null) {
      try {
        helper.close();
      } catch (RuntimeException e) {
        // already closed
      }
    }
    helper = null;
    db = null;
  }

  /** The open database, opened on first use. */
  private SQLiteDatabase db(String function) {
    if (db != null && db.isOpen()) {
      return db;
    }
    try {
      helper = new SQLiteOpenHelper(form, databaseName + ".db", null, 1) {
        @Override
        public void onCreate(SQLiteDatabase d) {
          // Tables are made when they are first used.
        }

        @Override
        public void onUpgrade(SQLiteDatabase d, int oldVersion, int newVersion) {
          // Version 1 only; never drop the user's data.
        }
      };
      db = helper.getWritableDatabase();
      ensureTable(db, table);
      return db;
    } catch (RuntimeException e) {
      Log.e(LOG_TAG, "open", e);
      ErrorOccurred(function, "Could not open the database: " + e.getMessage());
      return null;
    }
  }

  private static String quoted(String name) {
    return "\"" + name + "\"";
  }

  private static void ensureTable(SQLiteDatabase d, String name) {
    d.execSQL("CREATE TABLE IF NOT EXISTS " + quoted(name)
        + " (tag TEXT PRIMARY KEY, value TEXT)");
  }

  private boolean validTable(String function, String name) {
    if (name == null || !NAME.matcher(name).matches()) {
      ErrorOccurred(function, "The table name \"" + name + "\" can only have letters, digits and"
          + " _ and cannot start with a digit.");
      return false;
    }
    return true;
  }

  private static String toJson(Object value) {
    try {
      return JsonUtil.getJsonRepresentation(value);
    } catch (JSONException e) {
      return JSONObject.quote(String.valueOf(value));
    }
  }

  private static Object fromJson(String stored) {
    if (stored == null) {
      return "";
    }
    try {
      return JsonUtil.getObjectFromJson(stored, true);
    } catch (JSONException e) {
      // Text saved by the EnhancedDB extension, which kept plain text.
      return stored;
    }
  }

  // ------------------------------------------------------------ Properties

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "EnhancedDB")
  @SimpleProperty(description = "The name of the database file on the phone. Apps can keep "
      + "several databases with different names.")
  public void DatabaseName(String name) {
    String n = name == null ? "" : name.trim();
    if (n.endsWith(".db")) {
      n = n.substring(0, n.length() - 3);
    }
    if (!FILE.matcher(n).matches()) {
      ErrorOccurred("DatabaseName", "The database name can only have letters, digits, . _ and -.");
      return;
    }
    if (!n.equals(databaseName)) {
      databaseName = n;
      close();
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String DatabaseName() {
    return databaseName;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "data")
  @SimpleProperty(description = "The table that the blocks use now. It is made the first time "
      + "it is used.")
  public void Table(String name) {
    if (!validTable("Table", name)) {
      return;
    }
    table = name;
    SQLiteDatabase d = db != null && db.isOpen() ? db : null;
    if (d != null) {
      ensureTable(d, table);
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public String Table() {
    return table;
  }

  // ------------------------------------------------------------ Blocks of the extension

  @SimpleFunction(description = "Opens the database with this name (made if it is new). The "
      + "same as setting DatabaseName.")
  public void InitializeDB(String dbName) {
    DatabaseName(dbName);
    db("InitializeDB");
  }

  @SimpleFunction(description = "Uses this table from now on, and makes it if it is new. The "
      + "same as setting Table.")
  public void SetTable(String tableName) {
    Table(tableName);
  }

  @SimpleFunction(description = "Saves a value under a tag in the table. The value can be a "
      + "number, a text, a list or a dictionary.")
  public void SetValue(String tag, Object value) {
    SQLiteDatabase d = db("SetValue");
    if (d == null) {
      return;
    }
    try {
      ContentValues v = new ContentValues();
      v.put("tag", tag);
      v.put("value", toJson(value));
      d.insertWithOnConflict(quoted(table), null, v, SQLiteDatabase.CONFLICT_REPLACE);
    } catch (RuntimeException e) {
      ErrorOccurred("SetValue", e.getMessage());
    }
  }

  @SimpleFunction(description = "The value saved under the tag, or valueIfTagNotThere when "
      + "the tag has no value.")
  public Object GetValue(String tag, Object valueIfTagNotThere) {
    SQLiteDatabase d = db("GetValue");
    if (d == null) {
      return valueIfTagNotThere;
    }
    Cursor c = null;
    try {
      c = d.rawQuery("SELECT value FROM " + quoted(table) + " WHERE tag=?", new String[] {tag});
      return c.moveToFirst() ? fromJson(c.getString(0)) : valueIfTagNotThere;
    } catch (RuntimeException e) {
      ErrorOccurred("GetValue", e.getMessage());
      return valueIfTagNotThere;
    } finally {
      if (c != null) {
        c.close();
      }
    }
  }

  @SimpleFunction(description = "Whether the tag has a value in the table.")
  public boolean Exists(String tag) {
    SQLiteDatabase d = db("Exists");
    if (d == null) {
      return false;
    }
    Cursor c = null;
    try {
      c = d.rawQuery("SELECT 1 FROM " + quoted(table) + " WHERE tag=?", new String[] {tag});
      return c.moveToFirst();
    } catch (RuntimeException e) {
      ErrorOccurred("Exists", e.getMessage());
      return false;
    } finally {
      if (c != null) {
        c.close();
      }
    }
  }

  @SimpleFunction(description = "The list of every tag in the table, in alphabetical order.")
  public List<String> GetAllKeys() {
    List<String> keys = new ArrayList<String>();
    SQLiteDatabase d = db("GetAllKeys");
    if (d == null) {
      return keys;
    }
    Cursor c = null;
    try {
      c = d.rawQuery("SELECT tag FROM " + quoted(table) + " ORDER BY tag", null);
      while (c.moveToNext()) {
        keys.add(c.getString(0));
      }
    } catch (RuntimeException e) {
      ErrorOccurred("GetAllKeys", e.getMessage());
    } finally {
      if (c != null) {
        c.close();
      }
    }
    return keys;
  }

  @SimpleFunction(description = "How many tags the table has.")
  public int Count() {
    SQLiteDatabase d = db("Count");
    if (d == null) {
      return 0;
    }
    Cursor c = null;
    try {
      c = d.rawQuery("SELECT COUNT(*) FROM " + quoted(table), null);
      return c.moveToFirst() ? c.getInt(0) : 0;
    } catch (RuntimeException e) {
      ErrorOccurred("Count", e.getMessage());
      return 0;
    } finally {
      if (c != null) {
        c.close();
      }
    }
  }

  @SimpleFunction(description = "Removes the tag and its value from the table.")
  public void Remove(String tag) {
    SQLiteDatabase d = db("Remove");
    if (d == null) {
      return;
    }
    try {
      d.delete(quoted(table), "tag=?", new String[] {tag});
    } catch (RuntimeException e) {
      ErrorOccurred("Remove", e.getMessage());
    }
  }

  @SimpleFunction(description = "Removes every tag of the table now in use.")
  public void ClearDB() {
    SQLiteDatabase d = db("ClearDB");
    if (d == null) {
      return;
    }
    try {
      d.delete(quoted(table), null, null);
    } catch (RuntimeException e) {
      ErrorOccurred("ClearDB", e.getMessage());
    }
  }

  @SimpleFunction(description = "The names of every table in the database.")
  public List<String> GetTables() {
    List<String> names = new ArrayList<String>();
    SQLiteDatabase d = db("GetTables");
    if (d == null) {
      return names;
    }
    Cursor c = null;
    try {
      c = d.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE "
          + "'sqlite_%' AND name <> 'android_metadata' ORDER BY name", null);
      while (c.moveToNext()) {
        names.add(c.getString(0));
      }
    } catch (RuntimeException e) {
      ErrorOccurred("GetTables", e.getMessage());
    } finally {
      if (c != null) {
        c.close();
      }
    }
    return names;
  }

  @SimpleFunction(description = "Deletes a whole table with everything in it.")
  public void DeleteTable(String tableName) {
    if (!validTable("DeleteTable", tableName)) {
      return;
    }
    SQLiteDatabase d = db("DeleteTable");
    if (d == null) {
      return;
    }
    try {
      d.execSQL("DROP TABLE IF EXISTS " + quoted(tableName));
      if (tableName.equals(table)) {
        ensureTable(d, table);
      }
    } catch (RuntimeException e) {
      ErrorOccurred("DeleteTable", e.getMessage());
    }
  }

  @SimpleFunction(description = "The table now in use as JSON text: an object from each tag to "
      + "its value.")
  public String ExportDB() {
    JSONObject out = new JSONObject();
    SQLiteDatabase d = db("ExportDB");
    if (d == null) {
      return out.toString();
    }
    Cursor c = null;
    try {
      c = d.rawQuery("SELECT tag, value FROM " + quoted(table) + " ORDER BY tag", null);
      while (c.moveToNext()) {
        String stored = c.getString(1);
        Object value;
        try {
          value = new org.json.JSONTokener(stored).nextValue();
        } catch (JSONException e) {
          value = stored;
        }
        out.put(c.getString(0), value);
      }
    } catch (Exception e) {
      ErrorOccurred("ExportDB", e.getMessage());
    } finally {
      if (c != null) {
        c.close();
      }
    }
    return out.toString();
  }

  @SimpleFunction(description = "Saves every tag of a JSON object (as ExportDB makes) in the "
      + "table now in use, all at once. Returns how many tags were saved.")
  public int ImportDB(String jsonData) {
    SQLiteDatabase d = db("ImportDB");
    if (d == null) {
      return 0;
    }
    JSONObject json;
    try {
      json = new JSONObject(jsonData);
    } catch (JSONException e) {
      ErrorOccurred("ImportDB", "The text is not a JSON object: " + e.getMessage());
      return 0;
    }
    int count = 0;
    d.beginTransaction();
    try {
      for (Iterator<String> it = json.keys(); it.hasNext(); ) {
        String key = it.next();
        ContentValues v = new ContentValues();
        v.put("tag", key);
        Object value = json.get(key);
        v.put("value", value instanceof String ? JSONObject.quote((String) value)
            : String.valueOf(value));
        d.insertWithOnConflict(quoted(table), null, v, SQLiteDatabase.CONFLICT_REPLACE);
        count++;
      }
      d.setTransactionSuccessful();
    } catch (Exception e) {
      count = 0;
      ErrorOccurred("ImportDB", e.getMessage());
    } finally {
      d.endTransaction();
    }
    return count;
  }

  @SimpleEvent(description = "Something went wrong in a block. function names the block.")
  public void ErrorOccurred(String function, String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", function, message);
  }

  @Override
  public void onDestroy() {
    close();
  }
}
