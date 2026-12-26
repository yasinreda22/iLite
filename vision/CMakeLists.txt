# SPDX-License-Identifier: GPL-3.0-or-later
# VisionDroid compatibility module for iLite

add_library(visiondroid STATIC
  vision_stubs.cpp
  gaze_pinch_mapper.cpp
)

target_include_directories(visiondroid PUBLIC ${CMAKE_CURRENT_SOURCE_DIR})
target_compile_options(visiondroid PRIVATE
  -Wall -Wextra -Wno-unused-parameter -fno-exceptions -fno-rtti
)
