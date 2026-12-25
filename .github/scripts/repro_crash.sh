#!/usr/bin/env bash
set +e

adb install -r app/release/meridian-2.0.0.apk
RC=$?
echo "::notice::adb install rc=$RC"
if [ "$RC" -ne 0 ]; then
  exit 1
fi

adb logcat -c
adb shell am start -W -n app.meridian/.MainActivity > /tmp/start.txt 2>&1
START_RC=$?
cat /tmp/start.txt
echo "::notice::am start rc=$START_RC"
grep -E 'Status:|Error|Exception' /tmp/start.txt | head -n 4 | while IFS= read -r line; do
  echo "::notice::START: ${line:0:350}"
done

sleep 6
PID="$(adb shell pidof app.meridian | tr -d '\r\n')"
echo "::notice::pidof app.meridian='${PID}'"

adb logcat -d -b crash > /tmp/crash.txt 2>&1
cat /tmp/crash.txt
grep -E 'FATAL EXCEPTION|Process:|java\.|kotlin\.|android\.|Caused by:|at app\.meridian|at androidx\.' /tmp/crash.txt | head -n 12 | while IFS= read -r line; do
  echo "::error::CRASH: ${line:0:380}"
done

if [ -z "$PID" ] || grep -q 'FATAL EXCEPTION' /tmp/crash.txt; then
  adb logcat -d -t 200 | grep -E 'app\.meridian|AndroidRuntime|FATAL|Exception|Error' | tail -n 10 | while IFS= read -r line; do
    echo "::error::LOG: ${line:0:380}"
  done
  exit 1
fi
echo "::notice::meridian-2.0.0.apk stayed alive on API 34!"
