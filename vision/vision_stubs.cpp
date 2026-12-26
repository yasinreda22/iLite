// SPDX-License-Identifier: GPL-3.0-or-later
#include "vision_stubs.h"

#include <cstring>

namespace visiondroid {

namespace {

constexpr FrameworkStubInfo kVisionStubs[] = {
    {"CompositorServices",
     "/System/Library/Frameworks/CompositorServices.framework/CompositorServices",
     true},
    {"RealityKit",
     "/System/Library/Frameworks/RealityKit.framework/RealityKit",
     true},
    {"RealityFoundation",
     "/System/Library/PrivateFrameworks/RealityFoundation.framework/RealityFoundation",
     true},
    {"Spatial",
     "/System/Library/Frameworks/Spatial.framework/Spatial",
     true},
    {"ARKit",
     "/System/Library/Frameworks/ARKit.framework/ARKit",
     true},
};

// Generic no-op stub returning 0 / nil for unimplemented spatial calls in 2D mode.
extern "C" intptr_t visiondroid_noop_stub() { return 0; }

}  // namespace

void register_visionos_stubs() {
  // Stubs are statically registered in kVisionStubs for Phase 1.
}

bool is_stubbed_framework(const char* install_name) {
  if (!install_name) return false;
  for (const auto& stub : kVisionStubs) {
    if (std::strcmp(install_name, stub.install_name) == 0 ||
        std::strstr(install_name, stub.name) != nullptr) {
      return stub.loaded;
    }
  }
  return false;
}

void* resolve_stub_symbol(const char* framework_name, const char* symbol_name) {
  if (!framework_name || !symbol_name) return nullptr;
  if (is_stubbed_framework(framework_name)) {
    return reinterpret_cast<void*>(&visiondroid_noop_stub);
  }
  return nullptr;
}

}  // namespace visiondroid
