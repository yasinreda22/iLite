// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once

#include <cstdint>

namespace visiondroid {

struct FrameworkStubInfo {
  const char* name;
  const char* install_name;
  bool loaded;
};

/// Registers all visionOS-specific framework stubs (CompositorServices,
/// RealityKit, ARKit spatial, Spatial, etc.) so dyld/ObjC lookups do not
/// abort on launch for 2D WindowGroup apps.
void register_visionos_stubs();

/// Returns true if the given framework install path is handled by a VisionDroid stub.
bool is_stubbed_framework(const char* install_name);

/// Returns a pointer to a stub symbol table entry if available, or nullptr.
void* resolve_stub_symbol(const char* framework_name, const char* symbol_name);

}  // namespace visiondroid
