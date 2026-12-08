#!/usr/bin/env python3
"""Login real de punta a punta contra el gateway, manejado por adb.

Qué hace, sin intervención manual:

1. Comprueba que el gateway responde (`/actuator/health`).
2. Limpia los datos de la app (estado de sesión y outbox) y la arranca.
3. Escribe email y contraseña y pulsa Continue.
4. Si el backend pide enrolamiento MFA (HTTP 428 `mfaEnrollmentRequired`),
   lee el secreto que la app muestra en pantalla, calcula el TOTP y completa
   el alta; después repite el login con un código vigente.
5. Elige el primer sitio de operación y comprueba que se llegó al home.

Se apoya en `uiautomator dump` (árbol de accesibilidad de Compose) y en
`adb shell input`. Deja capturas y un resumen en el directorio de artefactos.

Uso, desde mobile-kmp/:

    ./scripts/e2e-login.py --email esantana@rannik.com --password 'Emmanuel@2885'
    ./scripts/e2e-login.py --keep-data      # no borra el estado de la app

Requiere: adb (ANDROID_HOME o PATH), Python 3 sin dependencias, el APK de
debug compilado y el backend levantado (`./start-all.sh --skip-build`).
"""

from __future__ import annotations

import argparse
import base64
import hashlib
import hmac
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import time
import urllib.error
import urllib.request
from dataclasses import dataclass

PKG = "com.aircargo.mobile"
ACTIVITY = f"{PKG}/.MainActivity"
GATEWAY = os.environ.get("GATEWAY", "http://localhost:8080")
ARTIFACTS = os.environ.get("ARTIFACTS", "/tmp/aircargo-mobile-e2e")


# --------------------------------------------------------------------------- #
# adb
# --------------------------------------------------------------------------- #
def find_adb() -> str:
    home = os.environ.get("ANDROID_HOME")
    if home:
        candidate = os.path.join(home, "platform-tools", "adb")
        if os.path.isfile(candidate) and os.access(candidate, os.X_OK):
            return candidate
    found = shutil.which("adb")
    if found:
        return found
    sys.exit("ERROR: no encuentro adb. Define ANDROID_HOME o instala platform-tools.")


ADB = find_adb()


def adb(*args: str, timeout: int = 60) -> str:
    result = subprocess.run(
        [ADB, *args], capture_output=True, text=True, timeout=timeout
    )
    if result.returncode != 0:
        raise RuntimeError(f"adb {' '.join(args)} falló: {result.stderr.strip()}")
    return result.stdout


def shell(*args: str, timeout: int = 60) -> str:
    return adb("shell", *args, timeout=timeout)


# --------------------------------------------------------------------------- #
# Árbol de accesibilidad
# --------------------------------------------------------------------------- #
@dataclass
class Node:
    text: str
    cls: str
    bounds: tuple[int, int, int, int]

    @property
    def center(self) -> tuple[int, int]:
        x1, y1, x2, y2 = self.bounds
        return (x1 + x2) // 2, (y1 + y2) // 2


NODE_RE = re.compile(r"<node[^>]*>")
BOUNDS_RE = re.compile(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')


def dump() -> list[Node]:
    for attempt in range(3):
        try:
            shell("uiautomator dump /sdcard/ui.xml")
            raw = shell("cat /sdcard/ui.xml")
            break
        except RuntimeError:
            if attempt == 2:
                raise
            time.sleep(0.5)
    nodes: list[Node] = []
    for match in NODE_RE.finditer(raw):
        tag = match.group(0)
        text = re.search(r'text="([^"]*)"', tag)
        cls = re.search(r'class="([^"]*)"', tag)
        bounds = BOUNDS_RE.search(tag)
        if text and bounds:
            nodes.append(
                Node(
                    text=text.group(1),
                    cls=(cls.group(1) if cls else ""),
                    bounds=tuple(int(v) for v in bounds.groups()),  # type: ignore[arg-type]
                )
            )
    return nodes


def texts(nodes: list[Node]) -> list[str]:
    return [n.text for n in nodes if n.text]


def wait_for(predicate, what: str, timeout: float = 30.0, interval: float = 1.0):
    deadline = time.time() + timeout
    last: list[Node] = []
    while time.time() < deadline:
        last = dump()
        if predicate(last):
            return last
        time.sleep(interval)
    raise AssertionError(
        f"no apareció «{what}» en {timeout:.0f}s. En pantalla: {texts(last)}"
    )


def has_any(nodes: list[Node], needles: list[str]) -> bool:
    joined = " | ".join(texts(nodes))
    return any(needle.lower() in joined.lower() for needle in needles)


def find(nodes: list[Node], needle: str, cls: str | None = None) -> Node | None:
    for node in nodes:
        if needle.lower() == node.text.lower() and (cls is None or cls in node.cls):
            return node
    for node in nodes:
        if needle.lower() in node.text.lower() and (cls is None or cls in node.cls):
            return node
    return None


def tap(node: Node) -> None:
    x, y = node.center
    shell("input", "tap", str(x), str(y))


def type_text(value: str) -> None:
    """`input text` no acepta espacios ni algunos símbolos: se escapan uno a uno."""
    escaped = value.replace(" ", "%s")
    shell("input", "text", escaped)


def clear_field() -> None:
    shell("input", "keyevent", "KEYCODE_MOVE_END")
    for _ in range(48):
        shell("input", "keyevent", "KEYCODE_DEL")


def hide_ime() -> None:
    """El teclado en pantalla tapa los botones de abajo: se cierra antes de pulsar."""
    for _ in range(3):
        if "mInputShown=true" not in shell("dumpsys", "input_method"):
            return
        shell("input", "keyevent", "KEYCODE_BACK")
        time.sleep(0.4)


def fill(label: str, value: str) -> None:
    nodes = dump()
    # El campo editable es el EditText cuyo texto coincide con el label del
    # OutlinedTextField; si ya tiene contenido, se usa el índice del label.
    field = find(nodes, label, cls="EditText")
    if field is None:
        edits = [n for n in nodes if "EditText" in n.cls]
        labels = [n for n in nodes if n.text.strip().lower() == label.lower()]
        if labels and edits:
            x1, y1, x2, y2 = labels[0].bounds
            field = min(
                edits,
                key=lambda e: abs(e.bounds[1] - y1),
                default=None,
            )
        elif edits:
            field = edits[0]
    if field is None:
        raise AssertionError(f"no encuentro el campo «{label}»")
    tap(field)
    time.sleep(0.3)
    clear_field()
    type_text(value)
    time.sleep(0.3)
    hide_ime()
    time.sleep(0.3)


def screenshot(name: str) -> str:
    os.makedirs(ARTIFACTS, exist_ok=True)
    path = os.path.join(ARTIFACTS, f"{name}.png")
    with open(path, "wb") as handle:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=handle, check=True)
    return path


# --------------------------------------------------------------------------- #
# TOTP (RFC 6238, SHA-1/6 dígitos/30 s — lo que usa el backend)
# --------------------------------------------------------------------------- #
def totp(secret: str, at: float | None = None, period: int = 30, digits: int = 6) -> str:
    key = base64.b32decode(secret.strip().upper() + "=" * (-len(secret.strip()) % 8))
    counter = int((at if at is not None else time.time()) // period)
    digest = hmac.new(key, struct.pack(">Q", counter), hashlib.sha1).digest()
    offset = digest[-1] & 0x0F
    code = (struct.unpack(">I", digest[offset : offset + 4])[0] & 0x7FFFFFFF) % (10**digits)
    return str(code).zfill(digits)


def fresh_code(secret: str) -> str:
    """Evita generar un código a 2 s de caducar (el servidor admite ±1 periodo)."""
    now = time.time()
    remaining = 30 - (now % 30)
    if remaining < 6:
        time.sleep(remaining + 1)
    return totp(secret)


SECRET_RE = re.compile(r"\b[A-Z2-7]{26,}\b")


def read_secret(nodes: list[Node]) -> str | None:
    for node in nodes:
        candidate = node.text.strip()
        if SECRET_RE.fullmatch(candidate):
            return candidate
    return None


# --------------------------------------------------------------------------- #
# Backend
# --------------------------------------------------------------------------- #
def gateway_alive() -> bool:
    try:
        with urllib.request.urlopen(f"{GATEWAY}/actuator/health", timeout=4) as response:
            payload = json.loads(response.read().decode())
        return payload.get("status") == "UP"
    except (urllib.error.URLError, TimeoutError, ValueError):
        return False


# --------------------------------------------------------------------------- #
# Flujo
# --------------------------------------------------------------------------- #
def run(email: str, password: str, keep_data: bool) -> int:
    if not gateway_alive():
        print(f"✗ El gateway no responde en {GATEWAY}. Levántalo con ./start-all.sh --skip-build")
        return 1
    print(f"✓ Gateway UP en {GATEWAY}")

    adb("get-state")
    if not keep_data:
        shell("pm", "clear", PKG)
        print("· datos de la app borrados (sesión y outbox)")
    shell("am", "start", "-W", "-n", ACTIVITY)
    time.sleep(2)

    wait_for(lambda n: has_any(n, ["sign in", "choose operating site", "Receipts"]), "pantalla de login")
    nodes = dump()
    if has_any(nodes, ["choose operating site", "Receipts"]):
        print("· la app ya tenía sesión activa; se omite el login")
        return 0

    print("· escribiendo credenciales")
    fill("Email", email)
    fill("Password", password)
    nodes = dump()
    submit = find(nodes, "Continue")
    if submit is None:
        raise AssertionError("no encuentro el botón Continue")
    tap(submit)
    time.sleep(2)

    # Enrolamiento MFA (428 mfaEnrollmentRequired) o petición de código (428 mfaRequired).
    nodes = dump()
    if has_any(nodes, ["two-factor", "authenticator"]):
        secret = read_secret(nodes)
        if secret is None:
            raise AssertionError(f"no encuentro el secreto MFA. En pantalla: {texts(nodes)}")
        print(f"· enrolamiento MFA: secreto {secret}")
        screenshot("01-mfa-setup")
        verify_button = "Verify and finish setup"
        for attempt in range(2):
            fill("Authenticator code", fresh_code(secret))
            nodes = dump()
            verify = find(nodes, verify_button)
            if verify is None:
                raise AssertionError(f"no encuentro el botón de verificación. En pantalla: {texts(nodes)}")
            tap(verify)
            try:
                # La pantalla de alta desaparece cuando el backend acepta el código.
                wait_for(lambda n: not has_any(n, [verify_button]), "MFA configurado", timeout=15)
                break
            except AssertionError:
                nodes = dump()
                if has_any(nodes, ["invalid", "inválido"]):
                    print("· el código fue rechazado; se reintenta con uno nuevo")
                    continue
                raise
        else:
            raise AssertionError("el backend rechazó dos códigos consecutivos")
        print("· MFA enrolado; se repite el login con un código vigente")
        nodes = wait_for(lambda n: has_any(n, ["MFA is set up", verify_button]), "aviso de MFA listo")
        nodes = dump()
        fill("Authenticator code", fresh_code(secret))
        nodes = dump()
        submit = find(nodes, "Verify and continue") or find(nodes, "Continue")
        if submit is None:
            raise AssertionError(f"no encuentro el botón de continuación. En pantalla: {texts(nodes)}")
        tap(submit)
    elif has_any(nodes, ["authenticator code"]):
        raise AssertionError(
            "la cuenta exige un código MFA ya existente; este script solo automatiza el enrolamiento"
        )

    print("· esperando sitio / home")
    nodes = wait_for(
        lambda n: has_any(n, ["choose operating site", "Receipts", "Scanner"]),
        "home o selección de sitio",
        timeout=40,
    )
    screenshot("02-post-login")

    site = find(nodes, "choose operating site")
    if site is not None:
        candidates = [n for n in nodes if "Button" in n.cls or n.text]
        codes = [n for n in candidates if re.fullmatch(r"[A-Z]{3}", n.text.strip())]
        target = codes[0] if codes else None
        if target is None:
            for node in nodes:
                if re.search(r"\b(SDQ|STI|PUJ|MIA)\b", node.text):
                    target = node
                    break
        if target is None:
            raise AssertionError(f"no encuentro un sitio para elegir. En pantalla: {texts(nodes)}")
        print(f"· eligiendo sitio {target.text.strip()[:40]}")
        tap(target)

    final = wait_for(
        lambda n: has_any(n, ["Receipts", "Scanner", "Flights"]),
        "home de la app",
        timeout=40,
    )
    screenshot("03-home")
    print("✓ login real completado: la app está en el home")
    print(f"  capturas en {ARTIFACTS}")
    print(f"  en pantalla: {texts(final)[:8]}")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--email", default=os.environ.get("E2E_EMAIL", "esantana@rannik.com"))
    parser.add_argument("--password", default=os.environ.get("E2E_PASSWORD"))
    parser.add_argument("--keep-data", action="store_true", help="no borra el estado de la app")
    args = parser.parse_args()
    if not args.password:
        parser.error("--password es obligatorio (o define E2E_PASSWORD)")
    try:
        return run(args.email, args.password, args.keep_data)
    except AssertionError as error:
        print(f"✗ {error}")
        screenshot("error")
        return 1


if __name__ == "__main__":
    sys.exit(main())
