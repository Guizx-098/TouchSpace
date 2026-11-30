#pragma once

#include "TouchTransformer.h"

inline bool runTouchTransformerSelfTest() {
    TouchTransformer t;
    t.setScale(2.0f, 3.0f);

    input_event e{};

    e.type = EV_ABS;
    e.code = ABS_MT_TRACKING_ID;
    e.value = 1;
    t.process(e);

    e.code = ABS_MT_POSITION_X;
    e.value = 1000;
    t.process(e);

    e.value = 1010;
    if (t.process(e).value != 1020) return false;

    e.value = 1005;
    if (t.process(e).value != 1010) return false;

    e.code = ABS_MT_POSITION_Y;
    e.value = 2000;
    t.process(e);

    e.value = 2010;
    if (t.process(e).value != 2030) return false;

    e.value = 2005;
    if (t.process(e).value != 2015) return false;

    e.code = ABS_MT_SLOT;
    e.value = 1;
    t.process(e);

    e.code = ABS_MT_TRACKING_ID;
    e.value = 2;
    t.process(e);

    e.code = ABS_MT_POSITION_X;
    e.value = 3000;
    t.process(e);

    e.value = 3004;
    if (t.process(e).value != 3008) return false;

    return true;
}
