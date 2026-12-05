#!/usr/bin/env bash
set -euo pipefail

export PATH="$HOME/.maestro/bin:$PATH"

APP_ID="io.appfactory.tapebrief"

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

if ! command -v maestro >/dev/null 2>&1; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
  export PATH="$HOME/.maestro/bin:$PATH"
fi

maestro --version

# Prevent background system ANR dialogs (e.g. Pixel Launcher) from stealing focus on CI emulators
adb shell settings put secure anr_show_background 0 || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: Could not find fossDebug APK under app/build/outputs/apk/foss/debug"
  exit 1
fi
echo "Installing $APK..."
adb install -r "$APK"

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

# Collect named screenshots into maestro-artifacts/buttons/ regardless of Maestro CWD behavior
if [ -d ".maestro/maestro-artifacts/buttons" ]; then
  find .maestro/maestro-artifacts/buttons -maxdepth 1 -name '*.png' -exec mv -f {} maestro-artifacts/buttons/ \; || true
  rm -rf .maestro/maestro-artifacts
fi
find . -maxdepth 1 -name '*.png' -exec mv -f {} maestro-artifacts/buttons/ \; || true
find .maestro -maxdepth 1 -name '*.png' -exec mv -f {} maestro-artifacts/buttons/ \; || true

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -INT screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# 13-Language Emulator Screenshot Sweep
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
I18N_FAIL=0

echo "=== Starting 13-language visual screenshot sweep ==="
adb shell pm clear "$APP_ID" || true
adb logcat -c || true

for LOCALE in "${LOCALES[@]}"; do
  echo "--- Capturing locale: $LOCALE ---"
  adb shell am force-stop "$APP_ID" || true
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 4

  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # Locate and tap the Settings tab in the 3-item bottom NavigationBar (RTL-aware)
  if adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1; then
    adb pull /sdcard/uidump.xml /tmp/uidump.xml >/dev/null 2>&1 || true
    COORDS=$(python3 - "$LOCALE" <<'PY'
import re, sys, xml.etree.ElementTree as ET
locale = sys.argv[1]
try:
    root = ET.parse("/tmp/uidump.xml").getroot()
except Exception:
    sys.exit(0)
candidates = []
for node in root.iter("node"):
    if node.attrib.get("clickable") == "true":
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        w = x2 - x1
        h = y2 - y1
        if y1 >= 1800 and 150 <= w <= 500 and 80 <= h <= 300:
            candidates.append((x1, y1, x2, y2))
# Group by y1 within 30px to find the 3-tab bottom bar row
best_row = []
for c in candidates:
    row = [o for o in candidates if abs(o[1] - c[1]) <= 30]
    if len(row) == 3:
        best_row = sorted(row, key=lambda r: r[0])
        break
if best_row:
    target = best_row[0] if locale == "ar" else best_row[-1]
    print(f"{(target[0]+target[2])//2} {(target[1]+target[3])//2}")
PY
)
    if [ -n "$COORDS" ]; then
      adb shell input tap $COORDS
      sleep 2
      adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
    else
      echo "WARN: Could not detect bottom bar bounds for $LOCALE; tapping fallback coordinate."
      if [ "$LOCALE" = "ar" ]; then
        adb shell input tap 180 2260
      else
        adb shell input tap 900 2260
      fi
      sleep 2
      adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
    fi
  fi

  if adb logcat -d | grep -E "FATAL EXCEPTION" | grep -q "$APP_ID"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat for locale $LOCALE"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    I18N_FAIL=1
  fi
  adb logcat -c || true
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Generate contact sheets using Pillow
python3 -m pip install -q pillow || true
python3 - <<'PY'
import glob, math, os
from PIL import Image, ImageDraw

def make_sheet(pattern, out_path, cols=5, thumb_w=270, thumb_h=600):
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No files matched {pattern}")
        return
    rows = math.ceil(len(files) / cols)
    pad = 16
    label_h = 28
    sheet = Image.new("RGB", (cols * (thumb_w + pad) + pad, rows * (thumb_h + label_h + pad) + pad), (20, 22, 26))
    draw = ImageDraw.Draw(sheet)
    for idx, f in enumerate(files):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        try:
            im = Image.open(f).convert("RGB")
            im.thumbnail((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(im, (x, y))
        except Exception as exc:
            print(f"Failed to load {f}: {exc}")
        draw.text((x + 4, y + thumb_h + 6), os.path.basename(f), fill=(235, 232, 225))
    sheet.save(out_path)
    print(f"Saved {out_path} ({len(files)} tiles)")

make_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=5)
make_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=6)
PY

echo "Button screenshots: $(find maestro-artifacts/buttons -name '*.png' | wc -l)"
echo "i18n screenshots: $(find maestro-artifacts/i18n -name '*.png' | wc -l)"

if [ "$I18N_FAIL" -ne 0 ]; then
  exit 1
fi
exit "$MAESTRO_EXIT"
