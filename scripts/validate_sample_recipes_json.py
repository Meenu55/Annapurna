#!/usr/bin/env python3
"""Validates community submitted sample recipe JSON files offline."""

import json
from pathlib import Path
import sys

REQUIRED_FIELDS = ("name", "category", "ingredients", "instructions")


def validate_file(path: Path) -> list[str]:
    errors = []
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        return [f"Invalid JSON: {exc}"]
    recipes = data.get("recipes") if isinstance(data, dict) else data
    if not isinstance(recipes, list) or not recipes:
        return ["Top level must be a non empty list or an object with a 'recipes' list."]
    for idx, item in enumerate(recipes, start=1):
        if not isinstance(item, dict):
            errors.append(f"Recipe #{idx} must be a JSON object.")
            continue
        name_val = item.get("name") or item.get("title")
        if not isinstance(name_val, str) or not name_val.strip():
            errors.append(f"Recipe #{idx} missing required non empty string field 'name' (or 'title').")
        for field in ("category", "ingredients", "instructions"):
            val = item.get(field)
            if not isinstance(val, str) or not val.strip():
                errors.append(f"Recipe #{idx} missing required non empty string field '{field}'.")
    return errors


def main() -> int:
    if len(sys.argv) < 2:
        print("Usage: python scripts/validate_sample_recipes_json.py <path-to-json>")
        return 2
    target = Path(sys.argv[1])
    if not target.exists():
        print(f"File not found: {target}")
        return 1
    errs = validate_file(target)
    if errs:
        for err in errs:
            print("ERROR:", err)
        return 1
    print(f"Sample recipe JSON PASSED: {target.name}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
