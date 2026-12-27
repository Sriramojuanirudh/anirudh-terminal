#!/usr/bin/env bash
set -u
adb wait-for-device
booted=0
for attempt in $(seq 1 60); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then
    booted=1
    break
  fi
  sleep 2
done
if [ "$booted" -ne 1 ]; then
  echo "ERROR: Android emulator did not report boot completion within 120 seconds."
  exit 1
fi
adb shell getprop sys.boot_completed
adb shell cmd package list packages >/dev/null
adb logcat -c
set +e
gradle connectedDebugAndroidTest
test_status=$?
set -e
adb logcat -b all -d -v threadtime > "$RUNNER_TEMP/android-emulator-logcat.txt" || true
grep -E 'FATAL EXCEPTION|AndroidRuntime|INSTRUMENTATION|Process .* died|am_crash|CRASH|networkstack|NetworkStack|system_server|lowmemorykiller|lmkd|Watchdog|ANR' "$RUNNER_TEMP/android-emulator-logcat.txt" | tail -n 500 || true
exit "$test_status"
