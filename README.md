# iLite

> **iDroid needs a flagship. iLite just needs a phone.**

**iLite** is a performance-tuned, low-footprint fork of [tiann/iDroid](https://github.com/tiann/iDroid) (GNU GPL v3.0).  
It keeps iDroid's native `ikernel` (`seccomp` + XNU syscall/Mach IPC translation) and `metal2vulkan` architecture, while tuning memory pressure, frame pacing, core boosting, and storage cleanup for mid-range devices.

## iDroid vs. iLite (By the Numbers)

| Metric | Upstream `tiann/iDroid` | `iLite` |
| --- | --- | --- |
| **Free Storage Needed** | ~50 GB (keeps ~11.44 GB IPSW unless manually removed) | **~38.5 GB** (`-delete-ipsw` removes the 11.44 GB / 10.65 GiB IPSW right after extraction) |
| **Memory Pressure Trigger (`vm.memory_pressure`)** | `< 25%` available | **`< 35%` available** (+10% / ~400–600 MB earlier widget & background shedding before Android `lmkd` kills the app) |
| **Frame-Pace Step-Down Recovery** | `16` spare frames | **`12` spare frames** (25% faster latency recovery after frame drops) |
| **SpringBoard P-Core Boost** | `80 ms` | **`120 ms`** (+50% longer performance-core window for animations) |
| **Pre-flight Device Check** | Inside app setup | **`scripts/check-device.py`** (instant CLI check for LSE, PAC, RAM, Vulkan, storage) |
| **Cloud APK Build** | `.github/workflows/apk.yml` | **`.github/workflows/apk.yml`** (full Mac + Linux NDK/Rust build) |

See [ILITE.md](ILITE.md) for the exact per-file changelog and [LICENSE](LICENSE) for GPL-3.0 terms.
