#!/usr/bin/env python3
"""Flags accidental API 26+ JDK calls that can fail on minSdk 24 Android devices."""

from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA_DIR = ROOT / "app" / "src" / "main" / "java"

FORBIDDEN_PATTERNS = [
    (re.compile(r"\bjava\.util\.Base64\b"), "java.util.Base64 (use android.util.Base64 on minSdk 24)"),
    (re.compile(r"\bList\.of\s*\("), "List.of() (use Arrays.asList / Collections.singletonList on minSdk 24)"),
    (re.compile(r"\bMap\.of\s*\("), "Map.of() (use HashMap/LinkedHashMap on minSdk 24)"),
    (re.compile(r"\bSet\.of\s*\("), "Set.of() (use HashSet/Collections.singleton on minSdk 24)"),
    (re.compile(r"\bFiles\.readString\s*\("), "Files.readString() (API 26+/Java 11)"),
    (re.compile(r"\bFiles\.writeString\s*\("), "Files.writeString() (API 26+/Java 11)"),
]


def main() -> int:
    findings = []
    for path in sorted(JAVA_DIR.rglob("*.java")):
        text = path.read_text(encoding="utf-8", errors="ignore")
        for idx, line in enumerate(text.splitlines(), start=1):
            stripped = line.strip()
            if stripped.startswith("//") or stripped.startswith("*"):
                continue
            for pattern, reason in FORBIDDEN_PATTERNS:
                if pattern.search(line):
                    findings.append(f"{path.relative_to(ROOT)}:{idx} -> {reason}")
    if findings:
        print("API 24 compatibility check found issues:")
        for item in findings:
            print("  ", item)
        return 1
    print("API 24 compatibility check PASSED: no forbidden API 26+ calls found.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
