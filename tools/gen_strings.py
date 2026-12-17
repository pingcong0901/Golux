#!/usr/bin/env python3
"""Generate Android strings.xml and iOS Localizable.strings from shared/strings.json.

Usage: python3 tools/gen_strings.py
"""
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "shared", "strings.json")

# index in the JSON arrays -> (android values dir, iOS lproj dir)
LANGS = [
    (0, "values-zh", "zh-Hans.lproj"),
    (1, "values", "en.lproj"),  # English is the default/fallback
    (2, "values-ms", "ms.lproj"),
]

PLACEHOLDER = re.compile(r"\{(\d+)\}")


def android_escape(s: str) -> str:
    s = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    s = s.replace("'", "\\'").replace('"', '\\"')
    if s.startswith("@") or s.startswith("?"):
        s = "\\" + s
    return PLACEHOLDER.sub(lambda m: "%" + str(int(m.group(1)) + 1) + "$s", s)


def ios_escape(s: str) -> str:
    s = s.replace("\\", "\\\\").replace('"', '\\"')
    return PLACEHOLDER.sub(lambda m: "%" + str(int(m.group(1)) + 1) + "$@", s)


def main() -> None:
    with open(SRC, encoding="utf-8") as f:
        data = {k: v for k, v in json.load(f).items() if not k.startswith("_")}

    for key, values in data.items():
        assert len(values) == 3, f"{key} needs exactly 3 translations"

    header = "Generated from shared/strings.json by tools/gen_strings.py. Do not edit."
    for idx, android_dir, ios_dir in LANGS:
        a_path = os.path.join(ROOT, "android", "app", "src", "main", "res", android_dir, "strings.xml")
        os.makedirs(os.path.dirname(a_path), exist_ok=True)
        with open(a_path, "w", encoding="utf-8") as f:
            f.write('<?xml version="1.0" encoding="utf-8"?>\n')
            f.write(f"<!-- {header} -->\n<resources>\n")
            for key, values in data.items():
                attrs = ' translatable="false"' if key == "app_name" and idx != 1 else ""
                if key == "app_name" and idx != 1:
                    continue  # only defined once, in the default locale
                f.write(f'    <string name="{key}"{attrs}>{android_escape(values[idx])}</string>\n')
            f.write("</resources>\n")

        i_path = os.path.join(ROOT, "ios", "Golux", "Resources", ios_dir, "Localizable.strings")
        os.makedirs(os.path.dirname(i_path), exist_ok=True)
        with open(i_path, "w", encoding="utf-8") as f:
            f.write(f"/* {header} */\n\n")
            for key, values in data.items():
                f.write(f'"{key}" = "{ios_escape(values[idx])}";\n')

    print(f"Generated {len(data)} keys x {len(LANGS)} languages")


if __name__ == "__main__":
    main()
