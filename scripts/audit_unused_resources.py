#!/usr/bin/env python3
"""Reports potentially unreferenced string keys and drawable files in read only mode."""

from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
STRINGS_XML = ROOT / "app" / "src" / "main" / "res" / "values" / "strings.xml"
DRAWABLE_DIR = ROOT / "app" / "src" / "main" / "res" / "drawable"
SRC_DIRS = [
    ROOT / "app" / "src" / "main" / "java",
    ROOT / "app" / "src" / "main" / "res" / "layout",
    ROOT / "app" / "src" / "main" / "res" / "xml",
    ROOT / "app" / "src" / "main" / "AndroidManifest.xml",
]


def load_corpus() -> str:
    parts = []
    for target in SRC_DIRS:
        if target.is_file():
            parts.append(target.read_text(encoding="utf-8", errors="ignore"))
        elif target.is_dir():
            for path in target.rglob("*"):
                if path.is_file() and path.suffix in {".java", ".kt", ".xml"}:
                    parts.append(path.read_text(encoding="utf-8", errors="ignore"))
    return "\n".join(parts)


def main() -> int:
    if not STRINGS_XML.exists():
        print("strings.xml not found.")
        return 1
    corpus = load_corpus()
    xml_text = STRINGS_XML.read_text(encoding="utf-8")
    keys = re.findall(r'<string\s+name="([^"]+)"', xml_text)
    unused_strings = [k for k in keys if f"R.string.{k}" not in corpus and f"@string/{k}" not in corpus]

    unused_drawables = []
    if DRAWABLE_DIR.exists():
        for path in sorted(DRAWABLE_DIR.glob("*.xml")):
            stem = path.stem
            if f"R.drawable.{stem}" not in corpus and f"@drawable/{stem}" not in corpus:
                unused_drawables.append(path.name)

    print(f"Audited {len(keys)} string keys: {len(unused_strings)} potentially unused.")
    print(f"Audited drawable XML files: {len(unused_drawables)} potentially unused.")
    if unused_drawables:
        print("Candidate drawables:", ", ".join(unused_drawables[:15]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
