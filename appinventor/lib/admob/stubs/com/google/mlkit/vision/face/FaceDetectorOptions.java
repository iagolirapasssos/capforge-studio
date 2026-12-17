package com.google.mlkit.vision.face;
public class FaceDetectorOptions {
  public static final int PERFORMANCE_MODE_FAST = 1;
  public static final int PERFORMANCE_MODE_ACCURATE = 2;
  public static final int CLASSIFICATION_MODE_ALL = 2;
  public static class Builder {
    public Builder setPerformanceMode(int mode) { return this; }
    public Builder setClassificationMode(int mode) { return this; }
    public Builder setMinFaceSize(float size) { return this; }
    public FaceDetectorOptions build() { return null; }
  }
}
