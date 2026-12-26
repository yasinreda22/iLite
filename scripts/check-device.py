#!/usr/bin/env python3
"""iLite Device Readiness & Optimization Checker (zero external dependencies)."""

import os
import platform
import shutil
import subprocess


def read_file(path: str) -> str:
    try:
        with open(path, "r", encoding="utf-8", errors="ignore") as f:
            return f.read()
    except OSError:
        return ""


def get_prop(name: str) -> str:
    try:
        out = subprocess.check_output(["getprop", name], stderr=subprocess.DEVNULL, text=True)
        return out.strip()
    except Exception:
        return "unknown"


def main() -> None:
    arch = platform.machine()
    release = platform.release()
    cpuinfo = read_file("/proc/cpuinfo")
    meminfo = read_file("/proc/meminfo")

    features = set()
    for line in cpuinfo.splitlines():
        if line.lower().startswith("features"):
            features.update(line.split(":", 1)[1].strip().split())
            break

    mem_total_kb = 0
    swap_total_kb = 0
    for line in meminfo.splitlines():
        if line.startswith("MemTotal:"):
            mem_total_kb = int(line.split()[1])
        elif line.startswith("SwapTotal:"):
            swap_total_kb = int(line.split()[1])

    mem_gb = mem_total_kb / (1024 * 1024)
    swap_gb = swap_total_kb / (1024 * 1024)

    storage_path = "/storage/emulated/0" if os.path.exists("/storage/emulated/0") else "/"
    total_b, used_b, free_b = shutil.disk_usage(storage_path)
    free_gb = free_b / (1024 ** 3)

    model = get_prop("ro.product.model")
    soc = get_prop("ro.soc.model")
    vulkan = get_prop("ro.hardware.vulkan")
    android_ver = get_prop("ro.build.version.release")

    has_atomics = "atomics" in features
    has_pac = "paca" in features and "pacg" in features

    print("=== iLite Device Readiness Report ===")
    print(f"Device   : {model} (Android {android_ver}, SoC: {soc})")
    print(f"Arch     : {arch} | Kernel: {release}")
    print(f"GPU/VK   : {vulkan}")
    print(f"CPU Flags: LSE atomics={'YES' if has_atomics else 'NO'}, PAC={'YES' if has_pac else 'NO'}")
    print(f"Memory   : {mem_gb:.1f} GiB RAM + {swap_gb:.1f} GiB Swap")
    print(f"Storage  : {free_gb:.1f} GiB free on {storage_path}")
    print()

    if not has_atomics:
        print("[BLOCKER] Missing LSE atomics — CPU cannot run native iOS binaries.")
    else:
        print("[OK] CPU supports LSE atomics.")

    if mem_gb < 6.0:
        print("[TIP] < 6 GiB RAM: enable iLite Low-RAM profile + Android Memory Extension.")
    else:
        print("[OK] RAM meets iLite baseline.")

    if free_gb < 25.0:
        print(f"[WARN] Only {free_gb:.1f} GiB free: use iLite Slim-Prep / Cloud Build (GitHub Actions).")
    else:
        print("[OK] Storage sufficient for local firmware prep.")


if __name__ == "__main__":
    main()
