// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime.vision;

import android.graphics.Bitmap;
import android.graphics.Rect;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The only class that calls Google ML Kit. Results come back as plain lists and maps, on the
 * main thread. Every model runs on the phone; nothing is sent to a server.
 */
public final class VisionSdk {
  /** Receives the result of one request. */
  public interface Result {
    void onResult(List<Map<String, Object>> items, String text);

    void onError(String message);
  }

  public VisionSdk() {
    // Fails here, with NoClassDefFoundError, when ML Kit is not in the app (the Companion).
    InputImage.class.getName();
  }

  private static Map<String, Object> box(Rect r) {
    Map<String, Object> m = new LinkedHashMap<>();
    if (r != null) {
      m.put("left", r.left);
      m.put("top", r.top);
      m.put("width", r.width());
      m.put("height", r.height());
    }
    return m;
  }

  private static OnFailureListener failure(final Result result) {
    return new OnFailureListener() {
      @Override
      public void onFailure(Exception e) {
        result.onError(String.valueOf(e.getMessage()));
      }
    };
  }

  public void recognizeText(Bitmap bitmap, final Result result) {
    final TextRecognizer client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    client.process(InputImage.fromBitmap(bitmap, 0))
        .addOnSuccessListener(new OnSuccessListener<Text>() {
          @Override
          public void onSuccess(Text text) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Text.TextBlock block : text.getTextBlocks()) {
              Map<String, Object> m = box(block.getBoundingBox());
              m.put("text", block.getText());
              items.add(m);
            }
            client.close();
            result.onResult(items, text.getText());
          }
        })
        .addOnFailureListener(failure(result));
  }

  public void detectFaces(Bitmap bitmap, boolean accurate, final Result result) {
    FaceDetectorOptions options = new FaceDetectorOptions.Builder()
        .setPerformanceMode(accurate ? FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE
            : FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .build();
    final FaceDetector client = FaceDetection.getClient(options);
    client.process(InputImage.fromBitmap(bitmap, 0))
        .addOnSuccessListener(new OnSuccessListener<List<Face>>() {
          @Override
          public void onSuccess(List<Face> faces) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Face f : faces) {
              Map<String, Object> m = box(f.getBoundingBox());
              m.put("smiling", prob(f.getSmilingProbability()));
              m.put("leftEyeOpen", prob(f.getLeftEyeOpenProbability()));
              m.put("rightEyeOpen", prob(f.getRightEyeOpenProbability()));
              m.put("headTurn", (double) f.getHeadEulerAngleY());
              m.put("headTilt", (double) f.getHeadEulerAngleZ());
              items.add(m);
            }
            client.close();
            result.onResult(items, "");
          }
        })
        .addOnFailureListener(failure(result));
  }

  private static double prob(Float p) {
    return p == null ? -1 : Math.round(p * 1000) / 1000.0;
  }

  public void detectBarcodes(Bitmap bitmap, final Result result) {
    final BarcodeScanner client = BarcodeScanning.getClient();
    client.process(InputImage.fromBitmap(bitmap, 0))
        .addOnSuccessListener(new OnSuccessListener<List<Barcode>>() {
          @Override
          public void onSuccess(List<Barcode> codes) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Barcode b : codes) {
              Map<String, Object> m = box(b.getBoundingBox());
              m.put("value", b.getRawValue() == null ? "" : b.getRawValue());
              m.put("format", format(b.getFormat()));
              items.add(m);
            }
            client.close();
            result.onResult(items, "");
          }
        })
        .addOnFailureListener(failure(result));
  }

  private static String format(int f) {
    switch (f) {
      case Barcode.FORMAT_QR_CODE: return "QR_CODE";
      case Barcode.FORMAT_EAN_13: return "EAN_13";
      case Barcode.FORMAT_EAN_8: return "EAN_8";
      case Barcode.FORMAT_UPC_A: return "UPC_A";
      case Barcode.FORMAT_UPC_E: return "UPC_E";
      case Barcode.FORMAT_CODE_128: return "CODE_128";
      case Barcode.FORMAT_CODE_39: return "CODE_39";
      case Barcode.FORMAT_CODE_93: return "CODE_93";
      case Barcode.FORMAT_CODABAR: return "CODABAR";
      case Barcode.FORMAT_ITF: return "ITF";
      case Barcode.FORMAT_DATA_MATRIX: return "DATA_MATRIX";
      case Barcode.FORMAT_PDF417: return "PDF417";
      case Barcode.FORMAT_AZTEC: return "AZTEC";
      default: return "UNKNOWN";
    }
  }

  public void labelImage(Bitmap bitmap, float minConfidence, final int maxResults,
      final Result result) {
    final ImageLabeler client = ImageLabeling.getClient(
        new ImageLabelerOptions.Builder().setConfidenceThreshold(minConfidence).build());
    client.process(InputImage.fromBitmap(bitmap, 0))
        .addOnSuccessListener(new OnSuccessListener<List<ImageLabel>>() {
          @Override
          public void onSuccess(List<ImageLabel> labels) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (ImageLabel l : labels) {
              if (maxResults > 0 && items.size() >= maxResults) {
                break;
              }
              Map<String, Object> m = new LinkedHashMap<>();
              m.put("label", l.getText());
              m.put("confidence", Math.round(l.getConfidence() * 1000) / 1000.0);
              items.add(m);
            }
            client.close();
            result.onResult(items, "");
          }
        })
        .addOnFailureListener(failure(result));
  }
}
