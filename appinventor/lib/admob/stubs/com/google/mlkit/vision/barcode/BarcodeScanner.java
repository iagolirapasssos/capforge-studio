package com.google.mlkit.vision.barcode;
public interface BarcodeScanner extends java.io.Closeable {
  com.google.android.gms.tasks.Task<java.util.List<com.google.mlkit.vision.barcode.common.Barcode>> process(com.google.mlkit.vision.common.InputImage image);
  void close();
}
