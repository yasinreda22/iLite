// SPDX-License-Identifier: GPL-3.0-or-later
#include "gaze_pinch_mapper.h"

namespace visiondroid {

namespace {
float clamp01(float v) {
  if (v < 0.0f) return 0.0f;
  if (v > 1.0f) return 1.0f;
  return v;
}
}  // namespace

SpatialInputEvent map_touch_to_gaze_pinch(float touch_x,
                                          float touch_y,
                                          float window_width,
                                          float window_height,
                                          TouchPhase phase) {
  float nx = (window_width > 0.0f) ? clamp01(touch_x / window_width) : 0.0f;
  float ny = (window_height > 0.0f) ? clamp01(touch_y / window_height) : 0.0f;

  bool pinch = (phase == TouchPhase::Began || phase == TouchPhase::Moved);

  return SpatialInputEvent{
      .gaze_x = nx,
      .gaze_y = ny,
      .pinch_active = pinch,
      .phase = phase,
  };
}

}  // namespace visiondroid
