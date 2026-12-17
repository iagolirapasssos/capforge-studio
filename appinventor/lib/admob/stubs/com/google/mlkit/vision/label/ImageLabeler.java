package com.google.mlkit.vision.label;
public interface ImageLabeler extends java.io.Closeable {
  com.google.android.gms.tasks.Task<java.util.List<ImageLabel>> process(com.google.mlkit.vision.common.InputImage image);
  void close();
}
