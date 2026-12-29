package com.example.shizuku;

import com.example.shizuku.ITouchEventCallback;

interface ITouchEventService {
    void destroy() = 16777114;
    String detectTouchDevice() = 1;
    void startListening(String devicePath, int minX, int maxX, int minY, int maxY, ITouchEventCallback callback) = 2;
    void stopListening() = 3;
}
