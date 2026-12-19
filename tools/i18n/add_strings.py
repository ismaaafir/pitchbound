#!/usr/bin/env python3
"""Adds new in-game strings to every language file. Usage: add_strings.py batch.json
batch.json: {"English key": {"pt": "...", "es": "...", ...}, ...}. Existing keys are overwritten."""
import json, sys, collections, pathlib
root = pathlib.Path(__file__).resolve().parents[2] / "core/src/main/resources/pitchbound/i18n"
batch = json.load(open(sys.argv[1], encoding="utf-8"))
langs = sorted({l for v in batch.values() for l in v})
for lang in langs:
    p = root / f"{lang}.json"
    d = json.load(open(p, encoding="utf-8"), object_pairs_hook=collections.OrderedDict) if p.exists() else collections.OrderedDict({"_note": "Pitchbound in-game text. Keys are the English text."})
    for k, v in batch.items():
        if lang in v: d[k] = v[lang]
    note = d.pop("_note", None)
    out = collections.OrderedDict()
    if note: out["_note"] = note
    for k in sorted(d): out[k] = d[k]
    json.dump(out, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(lang, len(out) - 1)
