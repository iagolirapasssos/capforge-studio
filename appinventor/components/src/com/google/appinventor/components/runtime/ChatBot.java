// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023-2026 MIT, All rights reserved
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.provider.MediaStore;
import android.text.format.DateFormat;
import android.widget.Toast;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.Provider;
import com.google.appinventor.components.annotations.ProviderModel;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.runtime.util.AiService;
import com.google.appinventor.components.runtime.util.AsynchUtil;
import com.google.appinventor.components.runtime.util.ErrorMessages;
import com.google.appinventor.components.runtime.util.FileUtil;
import com.google.appinventor.components.runtime.util.MediaUtil;
import com.google.appinventor.components.runtime.util.YailList;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * A chat window that talks to ChatGPT, Claude, Gemini or DeepSeek with the
 * developer's own API key.
 */
@DesignerComponent(version = YaVersion.CHATBOT_COMPONENT_VERSION,
    description = "<p>A chat window for talking with an AI. Pick the <code>Provider</code> "
        + "(<code>chatgpt</code>, <code>claude</code>, <code>gemini</code> or "
        + "<code>deepseek</code>), paste your own key from that company in <code>ApiKey</code>, "
        + "and the person using the app can type in the box at the bottom. Blocks can also "
        + "talk with <code>Converse</code> and <code>ConverseWithImage</code>. "
        + "<code>System</code> tells the AI how to behave. Set <code>Visible</code> to false to "
        + "use it only from blocks. The key travels inside the app, so use a key with a "
        + "spending limit. Works on Android and iOS.</p>",
    category = ComponentCategory.ARTIFICIALINTELLIGENCE,
    iconName = "images/chatbot.png")
@UsesPermissions(permissionNames = "android.permission.INTERNET")
@SimpleObject
public class ChatBot extends AndroidViewComponent implements ActivityResultListener {
  private static final int MAX_TURNS = 40;
  private static final int IMAGE_SIZE = 1024;

  private final Context context;
  private final LinearLayout root;
  private final ScrollView scroll;
  private final LinearLayout list;
  private final LinearLayout inputRow;
  private final EditText input;
  private final TextView sendButton;
  private final TextView attachButton;
  private final LinearLayout attachRow;
  private final ImageView attachPreview;
  private TextView typing;
  private Bitmap attached;
  private int pickRequest = 0;
  private long lastDay = -1;
  private boolean showAttach = true;
  private boolean showTimes = true;
  private boolean allowCopy = true;
  private boolean allowSave = true;
  private String copiedText = "Copied";
  private String savedText = "Saved in the gallery";

  private final List<AiService.Turn> history = new ArrayList<AiService.Turn>();
  private int generation = 0;
  private int pending = 0;

  private String apiKey = "";
  private String model = "";
  private String provider = AiService.CHATGPT;
  private String system = "";
  private String serviceURL = "DEFAULT";
  private String welcome = "";
  private int backgroundColor = Component.COLOR_WHITE;
  private int userBubble = 0xFF4F46E5;
  private int userText = Component.COLOR_WHITE;
  private int botBubble = 0xFFF1F5F9;
  private int botText = 0xFF0F172A;
  private float fontSize = 15f;
  private boolean showInput = true;

  public ChatBot(ComponentContainer container) {
    super(container);
    context = container.$context();
    root = new LinearLayout(context);
    root.setOrientation(LinearLayout.VERTICAL);

    scroll = new ScrollView(context);
    scroll.setFillViewport(true);
    list = new LinearLayout(context);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setPadding(dp(10), dp(8), dp(10), dp(8));
    scroll.addView(list, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT));
    root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0,
        1f));

    inputRow = new LinearLayout(context);
    inputRow.setOrientation(LinearLayout.HORIZONTAL);
    inputRow.setGravity(Gravity.CENTER_VERTICAL);
    inputRow.setPadding(dp(8), dp(6), dp(8), dp(8));
    input = new EditText(context);
    input.setHint("Type a message");
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    input.setMaxLines(4);
    input.setImeOptions(EditorInfo.IME_ACTION_SEND);
    input.setPadding(dp(14), dp(10), dp(14), dp(10));
    input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
      @Override
      public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
        if (actionId == EditorInfo.IME_ACTION_SEND) {
          sendTyped();
          return true;
        }
        return false;
      }
    });
    // A small preview of a picture chosen to send, with a tap to remove it.
    attachRow = new LinearLayout(context);
    attachRow.setPadding(dp(12), dp(6), dp(12), 0);
    attachRow.setVisibility(View.GONE);
    attachPreview = new ImageView(context);
    attachPreview.setAdjustViewBounds(true);
    attachPreview.setMaxHeight(dp(72));
    attachPreview.setMaxWidth(dp(120));
    attachPreview.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        clearAttachment();
      }
    });
    attachRow.addView(attachPreview, new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    root.addView(attachRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT));

    attachButton = new TextView(context);
    attachButton.setText("+");
    attachButton.setGravity(Gravity.CENTER);
    attachButton.setTextSize(22);
    attachButton.setContentDescription("Send a picture");
    attachButton.setPadding(dp(12), dp(4), dp(12), dp(6));
    attachButton.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        PickImage();
      }
    });
    LinearLayout.LayoutParams attachLp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    attachLp.setMargins(0, 0, dp(6), 0);
    inputRow.addView(attachButton, attachLp);
    inputRow.addView(input, new LinearLayout.LayoutParams(0,
        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    sendButton = new TextView(context);
    sendButton.setText("Send");
    sendButton.setGravity(Gravity.CENTER);
    sendButton.setPadding(dp(16), dp(10), dp(16), dp(10));
    sendButton.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        sendTyped();
      }
    });
    LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    sendLp.setMargins(dp(8), 0, 0, 0);
    inputRow.addView(sendButton, sendLp);
    root.addView(inputRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT));

    container.$add(this);
    Width(LENGTH_FILL_PARENT);
    Height(LENGTH_FILL_PARENT);
    applyColors();
  }

  @Override
  public View getView() {
    return root;
  }

  private int dp(float value) {
    return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
        context.getResources().getDisplayMetrics());
  }

  private static GradientDrawable rounded(int color, float radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(radius);
    return d;
  }

  private void applyColors() {
    root.setBackgroundColor(backgroundColor);
    GradientDrawable box = rounded(Component.COLOR_WHITE, dp(22));
    box.setStroke(dp(1), 0x33475569);
    input.setBackgroundDrawable(box);
    input.setTextColor(0xFF0F172A);
    input.setTextSize(fontSize);
    sendButton.setBackgroundDrawable(rounded(userBubble, dp(22)));
    sendButton.setTextColor(userText);
    sendButton.setTextSize(fontSize);
    attachButton.setBackgroundDrawable(rounded(0x1A475569, dp(22)));
    attachButton.setTextColor(userBubble);
    attachButton.setVisibility(showAttach ? View.VISIBLE : View.GONE);
    inputRow.setVisibility(showInput ? View.VISIBLE : View.GONE);
    for (int i = 0; i < list.getChildCount(); i++) {
      View row = list.getChildAt(i);
      Object tag = row.getTag();
      if (tag instanceof Boolean) {
        styleBubble(row, (Boolean) tag);
      }
    }
  }

  private void styleBubble(View row, boolean fromUser) {
    if (!(row instanceof LinearLayout) || ((LinearLayout) row).getChildCount() == 0) {
      return;
    }
    View bubble = ((LinearLayout) row).getChildAt(0);
    bubble.setBackgroundDrawable(rounded(fromUser ? userBubble : botBubble, dp(16)));
    if (bubble instanceof LinearLayout) {
      LinearLayout b = (LinearLayout) bubble;
      for (int i = 0; i < b.getChildCount(); i++) {
        if (b.getChildAt(i) instanceof TextView && b.getChildAt(i).getTag() == null) {
          TextView t = (TextView) b.getChildAt(i);
          t.setTextColor(fromUser ? userText : botText);
          t.setTextSize(fontSize);
        }
      }
    }
  }

  private TextView smallLabel(String text, int gravity) {
    TextView t = new TextView(context);
    t.setText(text);
    t.setTextSize(Math.max(10f, fontSize * 0.7f));
    t.setTextColor(0x99475569);
    t.setGravity(gravity);
    return t;
  }

  /** Shows the day once, before its first message. */
  private void dateSeparator(long now) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(now);
    long day = c.get(Calendar.YEAR) * 1000L + c.get(Calendar.DAY_OF_YEAR);
    if (day == lastDay) {
      return;
    }
    lastDay = day;
    TextView t = smallLabel(DateFormat.getLongDateFormat(context).format(new Date(now)),
        Gravity.CENTER);
    t.setPadding(0, dp(6), 0, dp(2));
    list.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  private void copyText(String text) {
    ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
    if (cm != null) {
      cm.setPrimaryClip(ClipData.newPlainText("ChatBot", text));
      if (copiedText.length() > 0) {
        Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show();
      }
      TextCopied(text);
    }
  }

  private View addBubble(String text, boolean fromUser, Bitmap picture, String imagePath) {
    final long now = System.currentTimeMillis();
    if (showTimes && !"...".equals(text)) {
      dateSeparator(now);
    }
    LinearLayout row = new LinearLayout(context);
    row.setGravity(fromUser ? Gravity.END : Gravity.START);
    row.setTag(fromUser);
    LinearLayout bubble = new LinearLayout(context);
    bubble.setOrientation(LinearLayout.VERTICAL);
    bubble.setPadding(dp(12), dp(8), dp(12), dp(8));
    if (picture == null && imagePath != null) {
      try {
        BitmapDrawable d = MediaUtil.getBitmapDrawable(container.$form(), imagePath);
        picture = d == null ? null : d.getBitmap();
      } catch (IOException e) {
        picture = null;
      }
    }
    if (picture != null) {
      final Bitmap shown = picture;
      ImageView image = new ImageView(context);
      image.setImageBitmap(picture);
      // A long press saves the picture in the phone's gallery.
      image.setOnLongClickListener(new View.OnLongClickListener() {
        @Override
        public boolean onLongClick(View v) {
          if (allowSave) {
            saveToGallery(shown);
          }
          return allowSave;
        }
      });
      image.setAdjustViewBounds(true);
      image.setMaxWidth(dp(220));
      image.setMaxHeight(dp(220));
      bubble.addView(image, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
          ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    if (text != null && text.length() > 0) {
      TextView t = new TextView(context);
      t.setText(text);
      t.setMaxWidth((int) (context.getResources().getDisplayMetrics().widthPixels * 0.78f));
      if (Build.VERSION.SDK_INT >= 11) {
        t.setTextIsSelectable(true);
      }
      bubble.addView(t);
      if (allowCopy && !"...".equals(text)) {
        final String words = text;
        bubble.setOnLongClickListener(new View.OnLongClickListener() {
          @Override
          public boolean onLongClick(View v) {
            copyText(words);
            return true;
          }
        });
      }
    }
    if (showTimes && !"...".equals(text)) {
      TextView time = smallLabel(DateFormat.getTimeFormat(context).format(new Date(now)),
          fromUser ? Gravity.END : Gravity.START);
      time.setTag("time");
      time.setTextColor(fromUser ? (userText & 0x00FFFFFF) | 0xB0000000 : (botText & 0x00FFFFFF) | 0x99000000);
      bubble.addView(time, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.setMargins(0, dp(4), 0, dp(4));
    row.addView(bubble, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT));
    list.addView(row, lp);
    styleBubble(row, fromUser);
    scrollToEnd();
    return row;
  }

  private void scrollToEnd() {
    scroll.post(new Runnable() {
      @Override
      public void run() {
        scroll.fullScroll(View.FOCUS_DOWN);
      }
    });
  }

  private void showTyping(boolean on) {
    if (on && typing == null) {
      View row = addBubble("...", false, null, null);
      typing = (TextView) ((LinearLayout) ((LinearLayout) row).getChildAt(0)).getChildAt(0);
    } else if (!on && typing != null && pending == 0) {
      View row = (View) typing.getParent().getParent();
      list.removeView(row);
      typing = null;
    }
  }

  private void sendTyped() {
    String text = input.getText().toString().trim();
    if ((text.isEmpty() && attached == null) || pending > 0) {
      return;
    }
    input.setText("");
    MessageSent(text);
    if (attached != null) {
      Bitmap picture = attached;
      clearAttachment();
      sendPicture(text.isEmpty() ? "What is in this picture?" : text, picture);
      return;
    }
    ask(text, null);
  }

  private void sendPicture(String question, Bitmap bitmap) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
    addBubble(question, true, bitmap, null);
    ask(question, new AiService.Picture(out.toByteArray(), "image/jpeg", ""));
  }

  private void clearAttachment() {
    attached = null;
    attachPreview.setImageBitmap(null);
    attachRow.setVisibility(View.GONE);
  }

  private static Bitmap shrink(Bitmap bitmap) {
    int w = bitmap.getWidth();
    int h = bitmap.getHeight();
    int longest = Math.max(w, h);
    if (longest <= IMAGE_SIZE) {
      return bitmap;
    }
    float scale = IMAGE_SIZE / (float) longest;
    return Bitmap.createScaledBitmap(bitmap, Math.max(1, Math.round(w * scale)),
        Math.max(1, Math.round(h * scale)), true);
  }

  private void saveToGallery(Bitmap bitmap) {
    try {
      String name = "ChatBot_" + System.currentTimeMillis() + ".jpg";
      String where;
      if (Build.VERSION.SDK_INT >= 29) {
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        v.put("relative_path", "Pictures/ChatBot");
        Uri uri = context.getContentResolver().insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) {
          throw new IOException("no gallery");
        }
        OutputStream out = context.getContentResolver().openOutputStream(uri);
        try {
          bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out);
        } finally {
          if (out != null) {
            out.close();
          }
        }
        where = uri.toString();
      } else {
        File outFile = FileUtil.getOutputFile("ChatBotImage");
        FileOutputStream out = new FileOutputStream(outFile);
        try {
          bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out);
        } finally {
          out.close();
        }
        where = Uri.fromFile(outFile).toString();
      }
      if (savedText.length() > 0) {
        Toast.makeText(context, savedText, Toast.LENGTH_SHORT).show();
      }
      ImageSaved(where);
    } catch (Exception e) {
      ErrorOccurred(-1, "Could not save the picture: " + e.getMessage());
    }
  }

  @SimpleFunction(description = "Opens the phone's gallery so the user can pick a picture to "
      + "send with the next message, like the + button.")
  public void PickImage() {
    if (pickRequest == 0) {
      pickRequest = container.$form().registerForActivityResult(this);
    }
    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
    intent.setType("image/*");
    try {
      container.$context().startActivityForResult(Intent.createChooser(intent, null), pickRequest);
    } catch (Exception e) {
      ErrorOccurred(-1, "Could not open the gallery.");
    }
  }

  @Override
  public void resultReturned(int requestCode, int resultCode, Intent data) {
    if (requestCode != pickRequest || resultCode != Activity.RESULT_OK || data == null
        || data.getData() == null) {
      return;
    }
    try {
      InputStream in = context.getContentResolver().openInputStream(data.getData());
      Bitmap bitmap;
      try {
        bitmap = BitmapFactory.decodeStream(in);
      } finally {
        if (in != null) {
          in.close();
        }
      }
      if (bitmap == null) {
        ErrorOccurred(-1, "Could not read the picture.");
        return;
      }
      attached = shrink(bitmap);
      attachPreview.setImageBitmap(attached);
      attachRow.setVisibility(View.VISIBLE);
      ImagePicked();
    } catch (Exception e) {
      ErrorOccurred(-1, "Could not read the picture: " + e.getMessage());
    }
  }

  @SimpleFunction(description = "Copies a text to the phone's clipboard.")
  public void CopyText(String text) {
    copyText(text == null ? "" : text);
  }

  @SimpleFunction(description = "Saves a picture (a file path, such as the fileName of "
      + "GotResponseWithImage) in the phone's gallery. ImageSaved tells where.")
  public void SaveImage(String path) {
    try {
      BitmapDrawable d = MediaUtil.getBitmapDrawable(container.$form(), path);
      if (d == null || d.getBitmap() == null) {
        ErrorOccurred(-1, "Could not read the picture.");
        return;
      }
      saveToGallery(d.getBitmap());
    } catch (IOException e) {
      ErrorOccurred(-1, "Could not read the picture: " + e.getMessage());
    }
  }

  private void ask(final String question, final AiService.Picture picture) {
    final int gen = generation;
    final List<AiService.Turn> snapshot = new ArrayList<AiService.Turn>(history);
    final String p = provider;
    final String m = model;
    final String k = apiKey;
    final String s = system;
    final String url = serviceURL;
    pending++;
    showTyping(true);
    AsynchUtil.runAsynchronously(new Runnable() {
      @Override
      public void run() {
        String answer = null;
        AiService.AiException error = null;
        try {
          answer = AiService.chat(p, m, k, s, snapshot, question, picture, url);
        } catch (AiService.AiException e) {
          error = e;
        }
        final String result = answer;
        final AiService.AiException failure = error;
        container.$form().runOnUiThread(new Runnable() {
          @Override
          public void run() {
            pending = Math.max(0, pending - 1);
            showTyping(false);
            if (gen != generation) {
              return;
            }
            if (failure != null) {
              addBubble(failure.getMessage(), false, null, null);
              ErrorOccurred(failure.code, failure.getMessage());
              return;
            }
            history.add(new AiService.Turn(true, picture == null ? question
                : question + "\n[image]"));
            history.add(new AiService.Turn(false, result));
            while (history.size() > MAX_TURNS) {
              history.remove(0);
            }
            addBubble(result, false, null, null);
            GotResponse(result);
          }
        });
      }
    });
  }

  @SimpleFunction(description = "Sends a question to the AI and shows it in the chat. "
      + "The answer arrives in GotResponse. The AI remembers the conversation until "
      + "ResetConversation.")
  public void Converse(String question) {
    addBubble(question, true, null, null);
    ask(question, null);
  }

  @SimpleFunction(description = "Sends a question with a picture (an Image, a Canvas or a file "
      + "path) to the AI. Works with ChatGPT, Claude and Gemini.")
  public void ConverseWithImage(String question, Object source) {
    Bitmap bitmap;
    try {
      bitmap = loadImage(source);
    } catch (IOException e) {
      bitmap = null;
    }
    if (bitmap == null) {
      ErrorOccurred(-1, "Could not read the picture.");
      return;
    }
    sendPicture(question, bitmap);
  }

  @SimpleFunction(description = "Shows a message in the chat without sending it to the AI. "
      + "Use fromUser true for the right side.")
  public void AddMessage(String text, boolean fromUser) {
    addBubble(text, fromUser, null, null);
  }

  @SimpleFunction(description = "Sends what is typed in the box, like pressing the button.")
  public void Send() {
    sendTyped();
  }

  @SimpleFunction(description = "Clears the chat and makes the AI forget the conversation.")
  public void ResetConversation() {
    generation++;
    history.clear();
    list.removeAllViews();
    lastDay = -1;
    typing = null;
    pending = 0;
    if (welcome.length() > 0) {
      addBubble(welcome, false, null, null);
    }
  }

  @SimpleFunction(description = "Makes a picture from a description. Works when Provider is "
      + "chatgpt or gemini. The picture arrives in GotResponseWithImage. For more picture "
      + "options use the ImageBot component.")
  public void CreateImage(final String description) {
    final String p = AiService.normalize(provider);
    final String k = apiKey;
    final String url = serviceURL;
    addBubble(description, true, null, null);
    pending++;
    showTyping(true);
    AsynchUtil.runAsynchronously(new Runnable() {
      @Override
      public void run() {
        String path = null;
        String text = "";
        AiService.AiException error = null;
        try {
          AiService.Picture pic = AiService.createImage(p, "", k, description, "", null, url);
          text = pic.text;
          path = save(pic.data);
        } catch (AiService.AiException e) {
          error = e;
        } catch (IOException e) {
          error = new AiService.AiException(ErrorMessages.ERROR_CANNOT_CREATE_FILE,
              "Could not save the picture.");
        }
        final String file = path;
        final String words = text;
        final AiService.AiException failure = error;
        container.$form().runOnUiThread(new Runnable() {
          @Override
          public void run() {
            pending = Math.max(0, pending - 1);
            showTyping(false);
            if (failure != null) {
              addBubble(failure.getMessage(), false, null, null);
              ErrorOccurred(failure.code, failure.getMessage());
              return;
            }
            addBubble(words, false, null, file);
            GotResponseWithImage(words, file);
          }
        });
      }
    });
  }

  private String save(byte[] data) throws IOException {
    File outFile = FileUtil.getOutputFile("ChatBotImage");
    FileOutputStream out = new FileOutputStream(outFile);
    try {
      out.write(data);
    } finally {
      out.close();
    }
    return Uri.fromFile(outFile).toString();
  }

  @SimpleFunction(description = "Asks the provider which models your key can use. The list "
      + "arrives in GotModels. Without an ApiKey it lists the suggested models.")
  public void GetModels() {
    final String p = provider;
    final String k = apiKey;
    final String url = serviceURL;
    AsynchUtil.runAsynchronously(new Runnable() {
      @Override
      public void run() {
        try {
          final List<String> models = AiService.listModels(p, k, url);
          container.$form().runOnUiThread(new Runnable() {
            @Override
            public void run() {
              GotModels(YailList.makeList(models));
            }
          });
        } catch (final AiService.AiException e) {
          container.$form().runOnUiThread(new Runnable() {
            @Override
            public void run() {
              ErrorOccurred(e.code, e.getMessage());
            }
          });
        }
      }
    });
  }

  @SimpleFunction(description = "Lists the providers: chatgpt, claude, gemini and deepseek. "
      + "The list arrives in GotProviders.")
  public void GetProviders() {
    final YailList providers = YailList.makeList(Arrays.asList(AiService.PROVIDERS));
    container.$form().runOnUiThread(new Runnable() {
      @Override
      public void run() {
        GotProviders(providers);
      }
    });
  }

  @SimpleFunction(description = "The suggested models for a provider, the first being the "
      + "one used when Model is empty.")
  public YailList SuggestedModels(String provider) {
    return YailList.makeList(Arrays.asList(AiService.chatModels(provider)));
  }

  @SimpleEvent(description = "The AI answered.")
  public void GotResponse(String responseText) {
    EventDispatcher.dispatchEvent(this, "GotResponse", responseText);
  }

  @SimpleEvent(description = "The AI made a picture. fileName is where it was saved.")
  public void GotResponseWithImage(String responseText, String fileName) {
    EventDispatcher.dispatchEvent(this, "GotResponseWithImage", responseText, fileName);
  }

  @SimpleEvent(description = "The person sent a message from the box at the bottom.")
  public void MessageSent(String text) {
    EventDispatcher.dispatchEvent(this, "MessageSent", text);
  }

  @SimpleEvent(description = "The list of models arrived.")
  public void GotModels(YailList models) {
    EventDispatcher.dispatchEvent(this, "GotModels", models);
  }

  @SimpleEvent(description = "The list of providers arrived.")
  public void GotProviders(YailList providers) {
    EventDispatcher.dispatchEvent(this, "GotProviders", providers);
  }

  @SimpleEvent(description = "Something went wrong, such as a wrong key, no credit left or no "
      + "internet.")
  public void ErrorOccurred(int responseCode, String responseText) {
    if (!EventDispatcher.dispatchEvent(this, "ErrorOccurred", responseCode, responseText)) {
      container.$form().dispatchErrorOccurredEvent(this, "ErrorOccurred",
          ErrorMessages.ERROR_CHATBOT_ERROR, responseCode, responseText);
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Tells the AI how to behave, for example \"You are a friendly math tutor\".")
  public String System() {
    return system;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA, defaultValue = "")
  @SimpleProperty
  public void System(String system) {
    this.system = system == null ? "" : system;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "")
  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Your API key from the provider (OpenAI, Anthropic, Google AI Studio or "
          + "DeepSeek).")
  public void ApiKey(String apikey) {
    this.apiKey = apikey == null ? "" : apikey;
  }

  @SimpleProperty
  public String ApiKey() {
    return apiKey;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "Which AI to use: chatgpt, claude, gemini or deepseek.")
  public String Provider() {
    return provider;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHATBOT_PROVIDER,
      defaultValue = "chatgpt")
  @SimpleProperty
  public void Provider(@Provider String provider) {
    this.provider = AiService.normalize(provider);
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The model to use. Empty uses the provider's suggested model.")
  public String Model() {
    return model;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_CHATBOT_MODEL,
      defaultValue = "")
  @SimpleProperty
  public void Model(@ProviderModel String model) {
    this.model = model == null ? "" : model.trim();
  }

  @SimpleProperty(category = PropertyCategory.ADVANCED,
      description = "Another address for the provider's API, such as your own proxy. "
          + "DEFAULT uses the provider's own address.")
  public String ServiceURL() {
    return serviceURL;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "DEFAULT")
  @SimpleProperty
  public void ServiceURL(String url) {
    serviceURL = url == null || url.trim().isEmpty() ? "DEFAULT" : url.trim();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "A first message from the AI shown when the chat is empty.")
  public String WelcomeMessage() {
    return welcome;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_TEXTAREA, defaultValue = "")
  @SimpleProperty
  public void WelcomeMessage(String text) {
    welcome = text == null ? "" : text;
    if (list.getChildCount() == 0 && welcome.length() > 0) {
      addBubble(welcome, false, null, null);
    } else if (list.getChildCount() == 1 && history.isEmpty() && pending == 0) {
      list.removeAllViews();
      if (welcome.length() > 0) {
        addBubble(welcome, false, null, null);
      }
    }
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The words shown in the empty typing box.")
  public String Hint() {
    return input.getHint() == null ? "" : input.getHint().toString();
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "Type a message")
  @SimpleProperty
  public void Hint(String hint) {
    input.setHint(hint);
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The words on the send button.")
  public String SendButtonText() {
    return sendButton.getText().toString();
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "Send")
  @SimpleProperty
  public void SendButtonText(String text) {
    sendButton.setText(text);
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "Shows the typing box and the send button.")
  public boolean ShowInput() {
    return showInput;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty
  public void ShowInput(boolean show) {
    showInput = show;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public float FontSize() {
    return fontSize;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_FLOAT,
      defaultValue = "15")
  @SimpleProperty
  public void FontSize(float size) {
    fontSize = size <= 0 ? 15f : size;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int BackgroundColor() {
    return backgroundColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty
  public void BackgroundColor(int argb) {
    backgroundColor = argb;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The color of the person's messages and of the send button.")
  public int UserBubbleColor() {
    return userBubble;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFF4F46E5")
  @SimpleProperty
  public void UserBubbleColor(int argb) {
    userBubble = argb;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int UserTextColor() {
    return userText;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty
  public void UserTextColor(int argb) {
    userText = argb;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE,
      description = "The color of the AI's messages.")
  public int BotBubbleColor() {
    return botBubble;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFFF1F5F9")
  @SimpleProperty
  public void BotBubbleColor(int argb) {
    botBubble = argb;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public int BotTextColor() {
    return botText;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = "&HFF0F172A")
  @SimpleProperty
  public void BotTextColor(int argb) {
    botText = argb;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "True while waiting for an answer.")
  public boolean Busy() {
    return pending > 0;
  }

  @SimpleEvent(description = "The user picked a picture with the + button or PickImage. It "
      + "goes with the next message.")
  public void ImagePicked() {
    EventDispatcher.dispatchEvent(this, "ImagePicked");
  }

  @SimpleEvent(description = "A text was copied to the clipboard, by a long press on a message "
      + "or by CopyText.")
  public void TextCopied(String text) {
    EventDispatcher.dispatchEvent(this, "TextCopied", text);
  }

  @SimpleEvent(description = "A picture was saved in the gallery, by a long press on it or by "
      + "SaveImage. path tells where.")
  public void ImageSaved(String path) {
    EventDispatcher.dispatchEvent(this, "ImageSaved", path);
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(description = "Shows the + button that sends a picture from the gallery.")
  public void ShowAttachButton(boolean show) {
    showAttach = show;
    applyColors();
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public boolean ShowAttachButton() {
    return showAttach;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(description = "Shows the time under each message and the date when the day "
      + "changes.")
  public void ShowTimestamps(boolean show) {
    showTimes = show;
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public boolean ShowTimestamps() {
    return showTimes;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(description = "A long press on a message copies its text.")
  public void CopyEnabled(boolean enabled) {
    allowCopy = enabled;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean CopyEnabled() {
    return allowCopy;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN, defaultValue = "True")
  @SimpleProperty(description = "A long press on a picture saves it in the gallery.")
  public void SaveImagesEnabled(boolean enabled) {
    allowSave = enabled;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public boolean SaveImagesEnabled() {
    return allowSave;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING, defaultValue = "Copied")
  @SimpleProperty(description = "The short note shown after a text is copied. Empty shows none.")
  public void CopiedMessage(String text) {
    copiedText = text == null ? "" : text;
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String CopiedMessage() {
    return copiedText;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_STRING,
      defaultValue = "Saved in the gallery")
  @SimpleProperty(description = "The short note shown after a picture is saved. Empty shows "
      + "none.")
  public void SavedMessage(String text) {
    savedText = text == null ? "" : text;
  }

  @SimpleProperty(category = PropertyCategory.APPEARANCE)
  public String SavedMessage() {
    return savedText;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The conversation as a list of [role, text] pairs, where role is user or "
          + "assistant.")
  public YailList Conversation() {
    List<YailList> out = new ArrayList<YailList>();
    for (AiService.Turn t : history) {
      out.add(YailList.makeList(Arrays.asList(t.fromUser ? "user" : "assistant", t.text)));
    }
    return YailList.makeList(out);
  }

  private Bitmap loadImage(Object source) throws IOException {
    Bitmap bitmap = null;
    if (source instanceof Canvas) {
      bitmap = ((Canvas) source).getBitmap();
    } else if (source instanceof Image) {
      Drawable d = ((Image) source).getView().getBackground();
      if (d instanceof BitmapDrawable) {
        bitmap = ((BitmapDrawable) d).getBitmap();
      }
    } else if (source != null) {
      BitmapDrawable d = MediaUtil.getBitmapDrawable(container.$form(), source.toString());
      bitmap = d == null ? null : d.getBitmap();
    }
    if (bitmap == null) {
      return null;
    }
    int w = bitmap.getWidth();
    int h = bitmap.getHeight();
    int longest = Math.max(w, h);
    if (longest > IMAGE_SIZE) {
      float scale = IMAGE_SIZE / (float) longest;
      bitmap = Bitmap.createScaledBitmap(bitmap, Math.max(1, Math.round(w * scale)),
          Math.max(1, Math.round(h * scale)), true);
    }
    return bitmap;
  }
}
