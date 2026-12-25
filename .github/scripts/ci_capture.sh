#!/usr/bin/env bash
set +e

adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
INSTALL1=$?
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
INSTALL2=$?
if [ "$INSTALL1" -ne 0 ] || [ "$INSTALL2" -ne 0 ]; then
  echo "::error::APK install failed: debug=$INSTALL1 test=$INSTALL2"
  exit 1
fi

adb shell pm grant app.meridian android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
adb logcat -c
adb shell am instrument -w -r -e class app.meridian.MeridianInstrumentedTest#captureAllRedesignScreens \
  app.meridian.test/androidx.test.runner.AndroidJUnitRunner > /tmp/meridian-capture.txt 2>&1
CAP_RC=$?
cat /tmp/meridian-capture.txt

if ! grep -q 'OK (' /tmp/meridian-capture.txt; then
  grep -E 'INSTRUMENTATION_STATUS: stack=|AssertionError|Exception|Error|FAILURES|No compose|Could not|shortMsg' /tmp/meridian-capture.txt | head -n 5 | while IFS= read -r line; do
    echo "::error::CAPTURE: ${line:0:400}"
  done
  adb logcat -d -t 100 | grep -E 'FATAL EXCEPTION|AndroidRuntime|Process: app.meridian' | tail -n 3 | while IFS= read -r line; do
    echo "::error::LOGCAT: ${line:0:400}"
  done
fi

mkdir -p docs/screenshots
CAPTURED=""
for img in home.png home-empty.png month.png search.png settings.png voice-blob.png editor.png calendar-picker.png; do
  adb exec-out run-as app.meridian cat "/data/user/0/app.meridian/files/screenshots/$img" > "docs/screenshots/$img" 2>/dev/null || true
  if [ ! -s "docs/screenshots/$img" ] || ! python3 -c "import sys; d=open(sys.argv[1],'rb').read(8); sys.exit(0 if d==b'\x89PNG\r\n\x1a\n' else 1)" "docs/screenshots/$img"; then
    rm -f "docs/screenshots/$img"
  else
    SZ=$(wc -c < "docs/screenshots/$img" | tr -d ' ')
    CAPTURED="${CAPTURED} ${img}(${SZ}B)"
  fi
done
echo "::notice::Captured screenshots:${CAPTURED:- none}"
ls -lh docs/screenshots

adb shell pm grant app.meridian android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
adb shell am instrument -w -r -e class app.meridian.MeridianInstrumentedTest#tenSecondReminderFiresAfterTaskIsRemoved \
  app.meridian.test/androidx.test.runner.AndroidJUnitRunner > /tmp/meridian-reminder.txt 2>&1
REM_RC=$?
cat /tmp/meridian-reminder.txt

if ! grep -q 'OK (' /tmp/meridian-reminder.txt; then
  grep -E 'INSTRUMENTATION_STATUS: stack=|AssertionError|Exception|Error|FAILURES|shortMsg' /tmp/meridian-reminder.txt | head -n 3 | while IFS= read -r line; do
    echo "::error::REMINDER: ${line:0:400}"
  done
fi

# Also verify a fresh default-prefs launch (VoiceBlobOverlay enabled + unmuted) stays alive
adb shell pm clear app.meridian >/dev/null 2>&1 || true
adb logcat -c
adb shell am start -W -n app.meridian/.MainActivity > /tmp/meridian-coldstart.txt 2>&1
cat /tmp/meridian-coldstart.txt
sleep 4
COLD_PID="$(adb shell pidof app.meridian | tr -d '\r\n')"
adb logcat -d -b crash > /tmp/meridian-crash.txt 2>&1
cat /tmp/meridian-crash.txt
if [ -z "$COLD_PID" ] || grep -q 'FATAL EXCEPTION' /tmp/meridian-crash.txt; then
  echo "::error::COLDSTART CRASH: pid='${COLD_PID}'"
  grep -E 'FATAL EXCEPTION|java\.|Caused by:|at app\.meridian' /tmp/meridian-crash.txt | head -n 6 | while IFS= read -r line; do
    echo "::error::CRASH: ${line:0:350}"
  done
  exit 1
fi
echo "::notice::Fresh default-prefs cold start alive (pid=${COLD_PID})"

if [ "$CAP_RC" -ne 0 ] || [ "$REM_RC" -ne 0 ] || ! grep -q 'OK (' /tmp/meridian-capture.txt || ! grep -q 'OK (' /tmp/meridian-reminder.txt; then
  exit 1
fi
echo "::notice::All instrumented tests and screenshot captures PASSED"
