#pragma once

#include <linux/input.h>
#include <array>
#include <algorithm>
#include <cmath>

class TouchTransformer {
public:
    static constexpr int SLOT_COUNT = 10;

    struct Slot {
        bool active = false;
        bool hasX = false;
        bool hasY = false;
        int rawX = 0;
        int rawY = 0;
        int outX = 0;
        int outY = 0;
    };

private:
    std::array<Slot, SLOT_COUNT> slots{};
    int currentSlot = 0;
    float scaleX = 1.0f;
    float scaleY = 1.0f;

    static int clampValue(int value, int maxValue) {
        return std::clamp(value, 0, maxValue);
    }

public:
    void setScale(float x, float y) {
        scaleX = std::clamp(x, 1.0f, 10.0f);
        scaleY = std::clamp(y, 1.0f, 10.0f);
    }

    input_event process(input_event event) {
        if (event.type != EV_ABS) return event;

        if (event.code == ABS_MT_SLOT) {
            currentSlot = std::clamp(
                event.value, 0, SLOT_COUNT - 1
            );
            return event;
        }

        Slot& slot = slots[currentSlot];

        if (event.code == ABS_MT_TRACKING_ID) {
            if (event.value < 0) {
                slot = Slot{};
            } else {
                slot = Slot{};
                slot.active = true;
            }
            return event;
        }

        if (!slot.active) return event;

        if (event.code == ABS_MT_POSITION_X) {
            if (!slot.hasX) {
                slot.rawX = event.value;
                slot.outX = event.value;
                slot.hasX = true;
            } else {
                int delta = event.value - slot.rawX;
                slot.rawX = event.value;
                slot.outX = clampValue(
                    slot.outX + static_cast<int>(
                        std::lround(delta * scaleX)
                    ), 10799
                );
            }
            event.value = slot.outX;
        }

        if (event.code == ABS_MT_POSITION_Y) {
            if (!slot.hasY) {
                slot.rawY = event.value;
                slot.outY = event.value;
                slot.hasY = true;
            } else {
                int delta = event.value - slot.rawY;
                slot.rawY = event.value;
                slot.outY = clampValue(
                    slot.outY + static_cast<int>(
                        std::lround(delta * scaleY)
                    ), 23399
                );
            }
            event.value = slot.outY;
        }

        return event;
    }
};
