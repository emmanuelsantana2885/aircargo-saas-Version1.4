#!/usr/bin/env bash
# Mide el arranque de la app en el dispositivo o emulador conectado (F01 / F20).
#
# Uso, desde mobile-kmp/:
#   ./scripts/measure-startup.sh                # 5 arranques fríos + 3 calientes
#   COLD_RUNS=10 ./scripts/measure-startup.sh   # muestra más grande
#   ./scripts/measure-startup.sh --auto         # arranca el AVD si no hay dispositivo
#
# Requisitos: adb en PATH o ANDROID_HOME apuntando al SDK, un dispositivo
# conectado (o `--auto` y el AVD ya creado) y el APK de debug ya generado
# (`./gradlew :androidApp:assembleDebug`).
#
# Salida: además de la tabla en pantalla, deja `startup.json` y `startup.md`
# en REPORT_DIR (por defecto build/reports/startup), listos para adjuntar a la
# evidencia de la fase.
#
# Qué mide: `am start -W` informa TotalTime, el tiempo desde que se pide la
# actividad hasta que se dibuja el primer fotograma. "Frío" = proceso muerto
# (force-stop antes de cada corrida); "caliente" = proceso vivo y actividad en
# segundo plano (HOT). Es una medición de regresión: sirve para comparar la
# misma máquina entre fases, no para certificar NFR-01 en la tablet real, que
# exige Macrobenchmark (StartupTimingMetric) en F20.

set -euo pipefail

PKG="com.aircargo.mobile"
ACTIVITY=".MainActivity"
COMPONENT="${PKG}/${ACTIVITY}"
COLD_RUNS="${COLD_RUNS:-5}"
HOT_RUNS="${HOT_RUNS:-3}"
SETTLE_SECONDS="${SETTLE_SECONDS:-3}"
AVD="${AVD:-AirCargo_Tablet_API_37.0}"
BOOT_TIMEOUT_SECONDS="${BOOT_TIMEOUT_SECONDS:-180}"
AUTO_BOOT=false

for arg in "$@"; do
  case "$arg" in
    --auto) AUTO_BOOT=true ;;
    -h|--help) sed -n '2,20p' "${BASH_SOURCE[0]}"; exit 0 ;;
    *) echo "Argumento desconocido: $arg" >&2; exit 2 ;;
  esac
done

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${APK:-$ROOT/androidApp/build/outputs/apk/debug/androidApp-debug.apk}"
REPORT_DIR="${REPORT_DIR:-$ROOT/build/reports/startup}"

if [[ -n "${ANDROID_HOME:-}" && -x "$ANDROID_HOME/platform-tools/adb" ]]; then
  ADB="$ANDROID_HOME/platform-tools/adb"
elif command -v adb >/dev/null 2>&1; then
  ADB="$(command -v adb)"
else
  echo "ERROR: no encuentro adb. Define ANDROID_HOME o instala platform-tools." >&2
  exit 1
fi

started_emulator=false
if ! "$ADB" get-state >/dev/null 2>&1; then
  if [[ "$AUTO_BOOT" != true ]]; then
    echo "ERROR: no hay dispositivo conectado. Arranca el emulador y reintenta:" >&2
    echo "  \$ANDROID_HOME/emulator/emulator -avd <avd> -no-window -no-snapshot -gpu swiftshader_indirect" >&2
    echo "  (o usa ./scripts/measure-startup.sh --auto)" >&2
    exit 1
  fi
  SDK_ROOT="${ANDROID_HOME:-$(cd "$(dirname "$ADB")/.." && pwd)}"
  EMULATOR="$SDK_ROOT/emulator/emulator"
  if [[ ! -x "$EMULATOR" ]]; then
    echo "ERROR: no encuentro el emulador en $EMULATOR" >&2
    exit 1
  fi
  echo "· arrancando AVD '$AVD' (sin ventana)…"
  ( setsid nohup "$EMULATOR" -avd "$AVD" -no-window -no-snapshot -no-boot-anim \
      -gpu swiftshader_indirect -no-audio -no-metrics >/tmp/aircargo-emulator.log 2>&1 & ) 
  started_emulator=true
  deadline=$((SECONDS + BOOT_TIMEOUT_SECONDS))
  until [[ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do
    if (( SECONDS > deadline )); then
      echo "ERROR: el AVD no terminó de arrancar en ${BOOT_TIMEOUT_SECONDS}s" >&2
      tail -5 /tmp/aircargo-emulator.log >&2
      exit 1
    fi
    sleep 2
  done
  # Deja que el sistema termine de asentar el primer arranque.
  sleep 5
fi

if [[ ! -f "$APK" ]]; then
  echo "ERROR: falta el APK en $APK" >&2
  echo "  ./gradlew :androidApp:assembleDebug" >&2
  exit 1
fi

model="$("$ADB" shell getprop ro.product.model | tr -d '\r')"
sdk="$("$ADB" shell getprop ro.build.version.sdk | tr -d '\r')"
size="$("$ADB" shell wm size | tr -d '\r' | sed 's/Physical size: //')"
density="$("$ADB" shell wm density | tr -d '\r' | sed 's/Physical density: //')"
echo "Dispositivo: ${model} · API ${sdk} · ${size} @ ${density} dpi"
echo "APK: $APK"

"$ADB" install -r "$APK" >/dev/null
"$ADB" logcat -c
"$ADB" shell am force-stop "$PKG"

median() {
  sort -n | awk '{v[NR]=$1} END {
    if (NR % 2) { printf "%.0f", v[(NR+1)/2] }
    else { printf "%.0f", (v[NR/2] + v[NR/2+1]) / 2 }
  }'
}

declare -a cold=()
cold_attempts=0
echo
echo "Arranque en frío (${COLD_RUNS} corridas válidas)…"
while [ "${#cold[@]}" -lt "$COLD_RUNS" ]; do
  cold_attempts=$((cold_attempts + 1))
  if [ "$cold_attempts" -gt $((COLD_RUNS * 3)) ]; then
    echo "ERROR: no consigo arranques en frío (¿la app se reinicia sola?)" >&2
    exit 1
  fi
  # Doble matada: force-stop no siempre libera el proceso en el primer intento.
  "$ADB" shell am force-stop "$PKG" >/dev/null 2>&1 || true
  "$ADB" shell am kill "$PKG" >/dev/null 2>&1 || true
  sleep "$SETTLE_SECONDS"
  out="$("$ADB" shell am start -W -n "$COMPONENT" | tr -d '\r')"
  total="$(echo "$out" | awk -F': ' '/TotalTime/{print $2}')"
  state="$(echo "$out" | awk -F': ' '/LaunchState/{print $2}')"
  if [[ -z "$total" ]]; then
    echo "ERROR: no pude leer TotalTime. Salida:" >&2
    echo "$out" >&2
    exit 1
  fi
  if [[ "$state" != "COLD" ]]; then
    # Se descarta: con el proceso vivo el número no es de arranque en frío.
    printf '  (descartada: %s ms en estado %s)\n' "$total" "${state:-?}"
    continue
  fi
  cold+=("$total")
  printf '  %d: %s ms (%s)\n' "${#cold[@]}" "$total" "$state"
done

declare -a hot=()
echo
echo "Arranque en caliente (${HOT_RUNS} corridas)…"
for i in $(seq 1 "$HOT_RUNS"); do
  "$ADB" shell input keyevent KEYCODE_HOME >/dev/null
  sleep 2
  out="$("$ADB" shell am start -W -n "$COMPONENT" | tr -d '\r')"
  total="$(echo "$out" | awk -F': ' '/TotalTime/{print $2}')"
  hot+=("$total")
  printf '  %d: %s ms\n' "$i" "$total"
done

cold_sorted="$(printf '%s\n' "${cold[@]}" | sort -n | tr '\n' ' ')"
hot_sorted="$(printf '%s\n' "${hot[@]}" | sort -n | tr '\n' ' ')"
cold_median="$(printf '%s\n' "${cold[@]}" | median)"
hot_median="$(printf '%s\n' "${hot[@]}" | median)"
cold_min="$(printf '%s\n' "${cold[@]}" | sort -n | head -1)"
cold_max="$(printf '%s\n' "${cold[@]}" | sort -n | tail -1)"

pss="$("$ADB" shell dumpsys meminfo "$PKG" | tr -d '\r' | awk '/TOTAL PSS/{print $3}' | head -1)"
crashes="$("$ADB" logcat -d | grep -cE 'FATAL EXCEPTION|ANR in com\.aircargo' || true)"

echo
echo "| Métrica | Valor |"
echo "|---------|-------|"
echo "| Arranque frío (mediana) | **${cold_median} ms** |"
echo "| Arranque frío (min–max) | ${cold_min}–${cold_max} ms |"
echo "| Arranque caliente (mediana) | **${hot_median} ms** |"
echo "| PSS tras arrancar | ${pss:-?} KB |"
echo "| Crashes/ANR en la sesión | ${crashes} |"
echo
echo "Muestras frías (ms): ${cold_sorted}"
echo "Muestras calientes (ms): ${hot_sorted}"

mkdir -p "$REPORT_DIR"
timestamp="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
cold_inline="$(printf '%s' "$cold_sorted" | sed 's/ *$//; s/ /, /g')"
hot_inline="$(printf '%s' "$hot_sorted" | sed 's/ *$//; s/ /, /g')"
cat > "$REPORT_DIR/startup.json" <<JSON
{
  "measuredAt": "$timestamp",
  "device": {"model": "$model", "api": "$sdk", "size": "$size", "densityDpi": "$density"},
  "apk": "$APK",
  "coldMs": {"median": $cold_median, "min": $cold_min, "max": $cold_max, "samples": [$cold_inline]},
  "hotMs": {"median": $hot_median, "samples": [$hot_inline]},
  "pssKb": ${pss:-0},
  "crashesOrAnr": ${crashes:-0}
}
JSON
{
  echo "# Arranque medido — $(date -u +%Y-%m-%dT%H:%MZ)"
  echo
  echo "Dispositivo: ${model} · API ${sdk} · ${size} @ ${density} dpi"
  echo
  echo "| Métrica | Valor |"
  echo "|---------|-------|"
  echo "| Arranque frío (mediana) | **${cold_median} ms** |"
  echo "| Arranque frío (min–max) | ${cold_min}–${cold_max} ms |"
  echo "| Arranque caliente (mediana) | **${hot_median} ms** |"
  echo "| PSS tras arrancar | ${pss:-?} KB |"
  echo "| Crashes/ANR | ${crashes} |"
  echo
  echo "Muestras frías (ms): ${cold_sorted}"
  echo "Muestras calientes (ms): ${hot_sorted}"
} > "$REPORT_DIR/startup.md"

echo
echo "Reporte: $REPORT_DIR/startup.md (+ startup.json)"
if [[ "$started_emulator" == true ]]; then
  echo "Nota: este script arrancó el AVD; se deja encendido para la siguiente medición."
fi
