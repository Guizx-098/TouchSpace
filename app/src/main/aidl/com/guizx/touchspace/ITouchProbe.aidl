package com.guizx.touchspace;

interface ITouchProbe {
    String runProbe(String eventPath) = 1;
    void destroy() = 16777114;
}
