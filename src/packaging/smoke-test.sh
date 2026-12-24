#!/usr/bin/env bash
# Starts an installed app and checks that its window opens, and that it then runs without errors for a while.
# Usage: src/packaging/smoke-test.sh <program>
# It uses an empty folder as the home of the user, so the real settings and the real log are not touched.
set -u
home=$(mktemp -d)
log="$home/.widget-overlay/app.log"
output="$home/output.txt"
javaHome=$home
command -v cygpath > /dev/null && javaHome=$(cygpath -m "$home")

JAVA_TOOL_OPTIONS="-Duser.home=$javaHome" "$1" > "$output" 2>&1 &
pid=$!
trap 'kill $pid 2>/dev/null; wait $pid 2>/dev/null' EXIT

fail() { echo "FAILED: $1"; cat "$output" "$log" 2>/dev/null; exit 1; }

for _ in $(seq 60); do
    grep -q "The window is open" "$log" 2>/dev/null && break
    kill -0 $pid 2>/dev/null || fail "the app ended"
    sleep 1
done
grep -q "The window is open" "$log" 2>/dev/null || fail "no window after a minute"
sleep 5
kill -0 $pid 2>/dev/null || fail "the app ended after its window opened"
grep -q " ERROR " "$log" && fail "errors in the log"
cat "$log"
echo "OK"
