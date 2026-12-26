// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once

#include <cstdint>

namespace visiondroid {

enum class TouchPhase : uint8_t {
  Began = 0,
  Moved = 1,
  Ended = 2,
  Cancelled = 3,
};

struct SpatialInputEvent {
  float gaze_x;      // Normalized [0.0, 1.0] in 2D window space
  float gaze_y;      // Normalized [0.0, 1.0] in 2D window space
  bool pinch_active; // True while finger is down
  TouchPhase phase;
};

/// Maps an Android 2D touch event on the tablet screen to a visionOS
/// Gaze + Pinch event for 2D WindowGroup interaction.
SpatialInputEvent map_touch_to_gaze_pinch(float touch_x,
                                          float touch_y,
                                          float window_width,
                                          float window_height,
                                          TouchPhase phase);

}  // namespace visiondroid
