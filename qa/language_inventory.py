"""Phase 0 of the multilingual update: which languages can the app speak, and what would they cost?

Crosses two open catalogs:
  * Piper voices that sherpa-onnx publishes (GitHub release "tts-models"), full-precision only
    (int8/fp16 variants are skipped: the app never trades quality for size);
  * Firefox translation models (Mozilla Remote Settings "translations-models"), with the same filter
    the app uses (TranslationCatalog.kt: major version <= 2, no filter or the Android filter).

A language is a candidate when it has at least one voice AND the app can translate into it and out of it
(directly with Portuguese, or through English). Prints a Markdown report with the sizes of each option.

Usage:
  python qa/language_inventory.py [--assets tts_assets.tsv] [--catalog records.json] > report.md
Without the cache arguments it downloads both lists (GitHub through the `gh` CLI, to avoid rate limits).
"""
import argparse
import json
import re
import subprocess
import urllib.request
from collections import defaultdict

CATALOG_URL = "https://firefox.settings.services.mozilla.com/v1/buckets/main/collections/translations-models/records"
GH = r"C:\Program Files\GitHub CLI\gh.exe"
RELEASE_VERSION = re.compile(r"^\d+(\.\d+)*$")
VOICE = re.compile(r"^vits-piper-([a-z]{2,3})_([A-Z]{2})-(.+)-(x_low|low|medium|high)\.tar\.bz2$")
# Firefox and Piper name two languages differently.
ALIASES = {"zh-Hans": "zh", "nb": "no"}
CURRENT_APK_MB = 111.8  # app-release.apk 1.1.1 (Faber + espeak-ng-data)
FABER_MB = 63.0  # what the bundled narrator weighs inside that APK


def load_assets(path):
    if path:
        text = open(path, encoding="utf-8").read()
    else:
        rid = subprocess.check_output([GH, "api", "repos/k2-fsa/sherpa-onnx/releases/tags/tts-models", "--jq", ".id"], text=True).strip()
        text = subprocess.check_output([GH, "api", "--paginate", f"repos/k2-fsa/sherpa-onnx/releases/{rid}/assets?per_page=100",
                                        "--jq", ".[] | [.name, .size] | @tsv"], text=True)
    voices = defaultdict(list)
    for line in text.splitlines():
        name, size = line.split("\t")
        m = VOICE.match(name)
        if not m:
            continue
        lang, region, speaker, quality = m.groups()
        voices[lang].append({"archive": name, "region": region, "speaker": speaker, "quality": quality, "mb": int(size) / 1e6})
    return voices


def load_pairs(path):
    if path:
        data = json.load(open(path, encoding="utf-8"))["data"]
    else:
        with urllib.request.urlopen(CATALOG_URL, timeout=60) as r:
            data = json.load(r)["data"]
    grouped = defaultdict(dict)
    for rec in data:
        if rec.get("filter_expression", "").strip() not in ("", "env.appinfo.OS == 'Android'"):
            continue
        v = rec.get("version", "")
        if not RELEASE_VERSION.match(v) or int(v.split(".")[0]) > 2:
            continue
        att = rec.get("attachment")
        if not att:
            continue
        src, dst = ALIASES.get(rec["fromLang"], rec["fromLang"]), ALIASES.get(rec["toLang"], rec["toLang"])
        grouped[(src, dst, v)][rec["fileType"]] = att["size"]
    best = {}
    for (src, dst, v), files in grouped.items():
        if "model" not in files or not ("vocab" in files or "srcvocab" in files):
            continue
        key = (src, dst)
        ver = tuple(int(x) for x in v.split("."))
        if key not in best or ver > best[key][0]:
            best[key] = (ver, sum(files.values()) / 1e6)
    return {k: mb for k, (_, mb) in best.items()}


def route_mb(pairs, src, dst):
    """Size of the models that take src to dst, or None. Direct first, else through English."""
    if src == dst:
        return 0.0
    if (src, dst) in pairs:
        return pairs[(src, dst)]
    if (src, "en") in pairs and ("en", dst) in pairs:
        return pairs[(src, "en")] + pairs[("en", dst)]
    return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--assets")
    ap.add_argument("--catalog")
    args = ap.parse_args()
    voices = load_assets(args.assets)
    pairs = load_pairs(args.catalog)
    mt_langs = {l for p in pairs for l in p}

    rows, missing_voice, missing_mt = [], [], []
    for lang in sorted(mt_langs | set(voices)):
        has_mt = lang == "en" or (("en", lang) in pairs and (lang, "en") in pairs)
        if lang == "pt":
            has_mt = True
        if not voices.get(lang):
            if lang in mt_langs:
                missing_voice.append(lang)
            continue
        if not has_mt:
            missing_mt.append(lang)
            continue
        vs = sorted(voices[lang], key=lambda v: ({"high": 0, "medium": 1, "low": 2, "x_low": 3}[v["quality"]], v["mb"]))
        good = [v for v in vs if v["quality"] in ("high", "medium")] or vs
        into = ("en", lang) in pairs and pairs[("en", lang)] or 0.0
        outof = (lang, "en") in pairs and pairs[(lang, "en")] or 0.0
        rows.append({
            "lang": lang,
            "voices": len(vs),
            "regions": ",".join(sorted({v["region"] for v in vs})),
            "best": good[0]["archive"],
            "voice_mb": good[0]["mb"],
            "all_voices_mb": sum(v["mb"] for v in vs),
            "mt_mb": into + outof,
        })

    print("# Inventário de idiomas (Fase 0)\n")
    print(f"Pares de tradução utilizáveis: {len(pairs)}. Idiomas com voz Piper: {len(voices)}. **Candidatos: {len(rows)}.**\n")
    print("| idioma | vozes | regiões | voz de referência | voz MB | todas as vozes MB | tradução en↔L MB |")
    print("|---|---|---|---|---|---|---|")
    for r in rows:
        print(f"| {r['lang']} | {r['voices']} | {r['regions']} | {r['best']} | {r['voice_mb']:.0f} | {r['all_voices_mb']:.0f} | {r['mt_mb']:.0f} |")
    one_voice = sum(r["voice_mb"] for r in rows if r["lang"] != "pt")
    all_voices = sum(r["all_voices_mb"] for r in rows) - FABER_MB
    mt_all = sum(pairs.values())
    mt_needed = sum(r["mt_mb"] for r in rows)
    print("\n## Tamanho do APK por opção\n")
    print(f"- (c) atual, só Faber: **{CURRENT_APK_MB:.0f} MB**")
    print(f"- (b) 1 voz por idioma + tradução en↔L de cada candidato: **{CURRENT_APK_MB + one_voice + mt_needed:,.0f} MB**")
    print(f"- (a) todas as vozes + todos os modelos de tradução: **{CURRENT_APK_MB + all_voices + mt_all:,.0f} MB**")
    per = [r["voice_mb"] + r["mt_mb"] for r in rows if r["lang"] not in ("pt",)]
    print(f"- Download sob demanda por idioma (1 voz + 2 modelos): mediana **{sorted(per)[len(per) // 2]:.0f} MB**, máximo {max(per):.0f} MB")
    print("\nLimites: GitHub Releases aceita arquivo de até 2 GB; Google Play aceita APK/base de até 200 MB (asset packs à parte).\n")
    print(f"Sem voz Piper (só tradução): {', '.join(sorted(missing_voice))}\n")
    print(f"Com voz mas sem tradução nos dois sentidos: {', '.join(sorted(missing_mt))}")


if __name__ == "__main__":
    main()
