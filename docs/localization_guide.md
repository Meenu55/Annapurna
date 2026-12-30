# Annapurna Localization and Translation Parity Guide

This guide documents how Annapurna organizes translated Android string resources, how locale configuration is wired, and which scripts verify key parity, format specifiers, plurals, and XML escaping across all supported languages.

For cooking terminology conventions across languages, see [translation-glossary.md](translation-glossary.md). For on-device translation of imported recipe metadata (separate from app UI strings), see [import-translation.md](import-translation.md).

## Supported Locales

Annapurna declares 6 supported locales in [locales_config.xml](../app/src/main/res/xml/locales_config.xml):

| Locale Tag | Language | Resource Directory | Strings File | Current Parity Baseline |
| :--- | :--- | :--- | :--- | :--- |
| `en` (base) | English | `app/src/main/res/values/` | `strings.xml` | 879 strings, 21 plurals |
| `hi` | Hindi | `app/src/main/res/values-hi/` | `strings.xml` | 879 strings, 21 plurals |
| `mr` | Marathi | `app/src/main/res/values-mr/` | `strings.xml` | 879 strings, 21 plurals |
| `gu` | Gujarati | `app/src/main/res/values-gu/` | `strings.xml` | 879 strings, 21 plurals |
| `ta` | Tamil | `app/src/main/res/values-ta/` | `strings.xml` | 879 strings, 21 plurals |
| `bn` | Bengali | `app/src/main/res/values-bn/` | `strings.xml` | 879 strings, 21 plurals |

Across all 6 resource files there are 5,274 `<string>` tags and 126 `<plurals>` blocks (21 per locale), including 115 base strings that contain positional format specifiers.

### Locale Configuration (`locales_config.xml`)

Per-app language selection relies on [locales_config.xml](../app/src/main/res/xml/locales_config.xml):

```xml
<?xml version="1.0" encoding="utf-8"?>
<locale-config xmlns:android="http://schemas.android.com/apk/res/android">
    <locale android:name="en" />
    <locale android:name="hi" />
    <locale android:name="mr" />
    <locale android:name="gu" />
    <locale android:name="ta" />
    <locale android:name="bn" />
</locale-config>
```

Keep this file in sync with the `values-*/strings.xml` directories whenever adding or removing a locale.

## String Key Parity Rules

1. Add or update user-visible text in `app/src/main/res/values/strings.xml` first.
2. Mirror every added, renamed, or removed `<string name="...">` and `<plurals name="...">` key across all 5 target locale files (`values-hi`, `values-mr`, `values-gu`, `values-ta`, `values-bn`).
3. Do not hardcode user-visible strings in Java code or XML layouts.
4. Keep documentation and resource comments concise and free of emoji characters.
5. Keep terminology consistent with [translation-glossary.md](translation-glossary.md) for cooking verbs, units, and recipe labels.

## Format Specifier and Placeholder Validation

When a string accepts runtime arguments, use positional Android format specifiers such as `%1$s`, `%2$d`, or `%1$f`:

- Keep the exact same set of specifiers (argument index and conversion type) across all 6 locales.
- You may reorder placeholders to match natural grammar in the target language (for example, placing `%2$s` before `%1$d`), as long as every specifier appears with the same type.
- Never drop a placeholder or convert a numeric specifier (`%1$d`) to a string specifier (`%1$s`) in a translation.

The repository enforces this with two complementary checks:

- [check_translations.py](../scripts/check_translations.py) compares `%(?:\d+\$)?[sdif]` placeholder sets across `values/` and the 5 target locales, exiting non-zero on missing keys, missing plurals, or placeholder mismatches.
- [validate_format_specifiers.py](../scripts/validate_format_specifiers.py) compares positional `%\d+\$[s|d|f]` specifiers across all 6 locales (note: it prints a summary and does not currently exit non-zero on mismatches, so read its output).

## Plurals and Quantity Rules

All 6 locales currently define matching `<plurals>` blocks using `one` and `other` quantity items (21 blocks per locale):

- Keep the `<plurals name="...">` attribute identical to `app/src/main/res/values/strings.xml`.
- Include both `quantity="one"` and `quantity="other"` items (plus any additional CLDR quantity tags if introduced for a new locale).
- Preserve placeholders (such as `%1$d`) inside every `<item>` that uses them in the base resource.

## XML Encoding and Escaping

- Save every `strings.xml` file as valid UTF-8 with an XML declaration (`<?xml version="1.0" encoding="utf-8"?>`).
- Escape XML special characters (`&amp;`, `&lt;`, `&gt;`) and Android string apostrophes (`\'`) when not wrapped in double quotes.
- Validate XML well-formedness and encoding across all 6 files using [check_string_encoding.py](../scripts/check_string_encoding.py) and [check_string_escaping.py](../scripts/check_string_escaping.py).

## Verification Commands

Run these Python scripts from the repository root after editing any `strings.xml` file:

```bash
python3 scripts/check_translations.py
python3 scripts/validate_format_specifiers.py
python3 scripts/check_string_plurals.py
python3 scripts/check_string_escaping.py
python3 scripts/check_string_encoding.py
python3 scripts/lint_string_keys.py
python3 scripts/audit_plural_rules.py
```

Additional helper scripts in `scripts/`:

- [pre_translate_strings.py](../scripts/pre_translate_strings.py) reports missing string key counts per target locale against `values/strings.xml`.
- [prune_unused_strings.py](../scripts/prune_unused_strings.py) counts string keys in `values/strings.xml`.
- [check_markdown_links.py](../scripts/check_markdown_links.py) verifies relative links across Markdown documentation (run in CI by the PR checklist workflow).

Note that `validate_format_specifiers.py`, `check_string_encoding.py`, `check_string_escaping.py`, and `check_string_plurals.py` report findings to stdout while returning exit code `0`, so inspect their printed output in addition to checking `check_translations.py`'s exit code.

## Adding a New Locale

To add a new language (using BCP 47 tag `<code>`):

1. Create `app/src/main/res/values-<code>/strings.xml` in UTF-8 containing all `<string>` and `<plurals>` entries from `app/src/main/res/values/strings.xml`.
2. Add `<locale android:name="<code>" />` to [locales_config.xml](../app/src/main/res/xml/locales_config.xml).
3. Add `values-<code>` (or `<code>`, matching the script's list format) to the locale lists in:
   - [check_translations.py](../scripts/check_translations.py) (`TARGET_LOCALES`)
   - [validate_format_specifiers.py](../scripts/validate_format_specifiers.py) (`LOCALES`)
   - [check_string_encoding.py](../scripts/check_string_encoding.py) (`LOCALES`)
   - [audit_plural_rules.py](../scripts/audit_plural_rules.py) (`locales`)
   - [pre_translate_strings.py](../scripts/pre_translate_strings.py) (`locales`)
4. Run all verification commands above and confirm zero missing keys, zero missing plurals, zero placeholder/specifier mismatches, and valid relative documentation links.
5. Update [translation-glossary.md](translation-glossary.md) with core cooking terms for the new language if applicable.
