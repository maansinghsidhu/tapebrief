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

# Warm up app & clear any post-boot system dialogs on slow CI emulators
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
sleep 6
adb shell am force-stop "$APP_ID" || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true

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

# Collect named button screenshots into maestro-artifacts/buttons/<nn>_<screen>_<action>.png
echo "Searching for Maestro screenshots..."
while IFS= read -r -d '' png; do
  base=$(basename "$png")
  clean="${base#*btn_}"
  cp -f "$png" "maestro-artifacts/buttons/$clean"
done < <(find maestro-artifacts/debug "$HOME/.maestro" -type f -name '*btn_*.png' -print0 2>/dev/null || true)
find . .maestro -maxdepth 2 -type f -name '*btn_*.png' -delete 2>/dev/null || true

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

  if [ "$LOCALE" = "ar" ]; then
    adb shell input tap 180 2260
  else
    adb shell input tap 900 2260
  fi
  sleep 2
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"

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

BTN_COUNT=$(find maestro-artifacts/buttons -name '*.png' | wc -l)
I18N_COUNT=$(find maestro-artifacts/i18n -name '*.png' | wc -l)
echo "Button screenshots: $BTN_COUNT"
echo "i18n screenshots: $I18N_COUNT"

if [ "$BTN_COUNT" -lt 25 ]; then
  echo "ERROR: Expected >= 25 button screenshots, got $BTN_COUNT"
  exit 1
fi
if [ "$I18N_COUNT" -lt 26 ]; then
  echo "ERROR: Expected 26 i18n screenshots, got $I18N_COUNT"
  exit 1
fi
if [ "$I18N_FAIL" -ne 0 ]; then
  exit 1
fi
exit "$MAESTRO_EXIT"
