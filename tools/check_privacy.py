#!/usr/bin/env python3
"""Fail CI if the Android app gains unreviewed permissions or telemetry SDKs."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
ROOT = Path(__file__).resolve().parents[1]
source_manifest = ROOT / "app/src/main/AndroidManifest.xml"
dependency_report = ROOT / "build/privacy-dependencies.txt"

def fail(message: str) -> None:
    print(f"PRIVACY CHECK FAILED: {message}", file=sys.stderr)
    raise SystemExit(1)

def inspect_manifest(path: Path) -> None:
    try:
        root = ET.parse(path).getroot()
    except (ET.ParseError, OSError) as exc:
        fail(f"cannot parse {path}: {exc}")

    permission_nodes = [
        node for node in root
        if node.tag in {"uses-permission", "uses-permission-sdk-23",
                        "uses-permission-sdk-m", "uses-permission-sdk-28"}
    ]
    if permission_nodes:
        details = []
        for node in permission_nodes:
            name = node.get(ANDROID + "name", "<unnamed>")
            max_sdk = node.get(ANDROID + "maxSdkVersion")
            suffix = f" (maxSdkVersion={max_sdk})" if max_sdk else ""
            details.append(f"{name}{suffix}")
        fail(
            f"{path.relative_to(ROOT)} declares permissions: {', '.join(details)}; "
            "inspect the dependency that contributed each permission before approving or removing it"
        )

    application = root.find("application")
    if application is None:
        fail(f"{path.relative_to(ROOT)} has no application element")
    if application.get(ANDROID + "allowBackup", "").lower() != "false":
        fail(f"{path.relative_to(ROOT)} must keep android:allowBackup=\"false\"")
    if application.get(ANDROID + "usesCleartextTraffic", "false").lower() == "true":
        fail(f"{path.relative_to(ROOT)} enables cleartext HTTP traffic")

if not source_manifest.is_file():
    fail("source AndroidManifest.xml is missing")
inspect_manifest(source_manifest)

merged = sorted(
    path for path in (ROOT / "app/build/intermediates").rglob("AndroidManifest.xml")
    if "merged_manifest" in str(path).lower() or "merged_manifests" in str(path).lower()
)
if not merged:
    fail("no merged Android manifest found; run processDebugMainManifest before this check")
for path in merged:
    inspect_manifest(path)

if not dependency_report.is_file():
    fail("Gradle runtime dependency report is missing")
report = dependency_report.read_text(encoding="utf-8", errors="replace").lower()
blocked = (
    "firebase-analytics", "google-analytics", "play-services-ads",
    "firebase-crashlytics", "sentry-android", "appcenter-analytics",
    "mixpanel", "amplitude-android", "adjust-android", "facebook-android-sdk",
)
found = [name for name in blocked if name in report]
if found:
    fail("unreviewed analytics/ads/crash SDK dependency detected: " + ", ".join(found))

print(f"PRIVACY CHECK PASSED: inspected source manifest and {len(merged)} merged manifest(s); no declared permissions, cleartext traffic, or known telemetry/ads SDKs detected.")
print("This automated check is a guardrail, not a complete security audit or proof that all data stays on-device.")
