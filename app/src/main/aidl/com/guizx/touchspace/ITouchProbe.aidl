package com.guizx.touchspace;

interface ITouchProbe {
    String runProbe(String eventPath, float scaleX, float scaleY) = 1;
    void setSensitivity(float scaleX, float scaleY) = 2;
    void destroy() = 16777114;
}
