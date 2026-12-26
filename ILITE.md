# iLite Changelog & Engineering Notes

Every change in **iLite** vs upstream **tiann/iDroid**, with exact before/after values:

## 1. Storage Reduction (`tools/fwprep/install.go`)
- **Before:** `fwprep install` extracted the `11,435,790,353` byte (`11.44 GB` / `10.65 GiB`) IPSW via `-local-ipsw` without deleting the source IPSW file automatically.
- **After:** Added `-delete-ipsw <path>` flag which removes the IPSW file on exit after extraction.
- **Expected Difference:** Saves **11.44 GB (10.65 GiB)** of storage immediately after firmware prep.

## 2. Earlier Low-RAM Shedding (`kernel/bsd_sysctl.cpp`)
- **Before:** `vm.memory_pressure` reported `1` only when `proc::memorystatus_level() < 25`.
- **After:** `vm.memory_pressure` reports `1` when `proc::memorystatus_level() < 35`.
- **Expected Difference:** Triggers iOS widget & background extension shedding **10% earlier** (~400–600 MB headroom on 4–6 GB devices) before Android's `lmkd` sends `SIGKILL` (`signal 9`) to the container.

## 3. Faster Frame-Pace Recovery (`kernel/frame_pace.h`)
- **Before:** `FramePace::shown()` required `16` consecutive spare frames (`spare_ >= 16`) before stepping down `later_` queue depth.
- **After:** Requires `12` consecutive spare frames (`spare_ >= 12`).
- **Expected Difference:** **25% faster** recovery from temporary GPU/compositor spikes back to lower input-to-display latency.

## 4. Longer Performance-Core Boost (`kernel/home_cores.h`)
- **Before:** `kLimitMs = 80` ms P-core affinity window for SpringBoard / app launch.
- **After:** `kLimitMs = 120` ms.
- **Expected Difference:** **+50% longer** performance-core (`Cortex-A710`) window for UI transitions on mid-range heterogeneous SoCs.

## 5. Device Readiness Checker (`scripts/check-device.py`)
- **Before:** No standalone CLI pre-flight check.
- **After:** Zero-dependency Python script checking LSE atomics, PAC, kernel, RAM/Swap, Vulkan, and free storage.
