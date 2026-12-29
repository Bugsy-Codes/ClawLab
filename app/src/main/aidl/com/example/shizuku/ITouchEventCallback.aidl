package com.example.shizuku;

interface ITouchEventCallback {
    void onTapDown(float normalizedX, float normalizedY, long timestampMs);
    void onDeviceDetected(String devicePath, int maxX, int maxY);
    void onError(String message);
}
