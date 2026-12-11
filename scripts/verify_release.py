"""Check the actual APK; no Android device or third-party Python packages required."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def verify(apk, build_tools, allow_unsigned=False):
    def tool(name, *args):
        suffix = ".exe" if os.name == "nt" and name == "aapt2" else ".bat" if os.name == "nt" else ""
        result = subprocess.run([str(build_tools / (name + suffix)), *map(str, args)],
                                capture_output=True, text=True, encoding="utf-8", errors="replace")
        if result.returncode:
            raise RuntimeError(f"{name} failed: {result.stderr[-2000:]}")
        return result.stdout

    badging = tool("aapt2", "dump", "badging", apk)
    package = re.search(r"package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging)
    if not package or package.group(1) != "dev.wetube.app":
        raise RuntimeError("Not the public WeTube application ID")
    manifest = tool("aapt2", "dump", "xmltree", "--file", "AndroidManifest.xml", apk)
    if "application-debuggable" in badging or re.search(r"android:(?:debuggable|testOnly).*0xffffffff", manifest):
        raise RuntimeError("Debuggable or test-only APK must not be distributed")
    with zipfile.ZipFile(apk) as archive:
        forbidden = [name for name in archive.namelist()
                     if name.lower().endswith((".jks", ".keystore", ".p12", ".pfx", "/.env", "signing.properties", "release.properties"))]
        if forbidden:
            raise RuntimeError("Private build material in APK: " + str(forbidden))
    catalog = (ROOT / "core/common/src/main/kotlin/dev/PLACEHOLDER/app/common/UiTextSources.kt").read_text(encoding="utf-8")
    keys = set(re.findall(r'^\s*"([a-zA-Z0-9_]+)"\s+to', catalog, re.M))
    resources = tool("aapt2", "dump", "resources", apk)
    available = set(re.findall(r"string/([a-zA-Z0-9_]+)", resources))
    missing = sorted(keys - available)
    if missing:
        raise RuntimeError("Translation resources were removed: " + str(missing))
    signature = None
    if not allow_unsigned:
        verified = tool("apksigner", "verify", "--verbose", "--print-certs", apk)
        if "Android Debug" in verified:
            raise RuntimeError("Public APK uses a debug certificate")
        digest = re.search(r"certificate SHA-256 digest: ([a-fA-F0-9]+)", verified)
        if not digest:
            raise RuntimeError("Signing certificate was not verified")
        signature = digest.group(1)
    report = {"apk": apk.name, "applicationId": package.group(1), "versionCode": int(package.group(2)),
              "versionName": package.group(3), "translations": len(keys), "debuggable": False,
              "sha256": hashlib.sha256(apk.read_bytes()).hexdigest(),
              "certificateSha256": signature, "signatureVerified": not allow_unsigned,
              "deviceTests": "not verified"}
    apk.with_suffix(".verification.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    if not allow_unsigned:
        apk.with_suffix(".apk.sha256").write_text(report["sha256"] + "  " + apk.name + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--build-tools", type=Path, required=True)
    parser.add_argument("--allow-unsigned", action="store_true", help="CI compile check only; not a distribution approval")
    args = parser.parse_args()
    verify(args.apk.resolve(), args.build_tools.resolve(), args.allow_unsigned)
