package com.guizx.touchspace;

interface ITouchProbe {
    String runProbe(String eventPath);
    void destroy() = 16777114;
}
