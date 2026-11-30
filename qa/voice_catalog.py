"""Phase 1, last step: turns the measurements into the app's voice catalog.

Inputs:
  * results.jsonl from qa/voice_bakeoff_multi.py (each voice's CER on 30 FLORES sentences, speech duration, pitch);
  * baseline.json from qa/whisper_baseline.py (Whisper's CER on native speakers reading the same kind of text);
  * the release's checksum.txt and asset list (SHA-256 and size of every archive).

The rule a voice must pass, written down so anyone can rerun it:
  * CER <= max(FLOOR, FACTOR x the human baseline of its language): understood almost as well as a person.
    A language without a FLEURS baseline must pass the FLOOR alone.
  * synthesis no more than MAX_SLOWDOWN x Faber's time: what the phone can keep up with.
  * at most 1 in 5 sentences badly garbled (CER > 20% on that sentence).
A language is offered when at least one voice passes and the app can translate into and out of it. Up to
PER_LANGUAGE voices are kept, the best first, with the other gender included when one passes.

Outputs app/src/main/java/.../tts/OtherLanguageVoices.kt and the Markdown table for docs/IDIOMAS.md.

    python qa/voice_catalog.py --results results.jsonl --baseline baseline.json --checksums checksum.txt --assets tts_assets.tsv
"""
import argparse
import json
import re
from pathlib import Path

FLOOR = 0.03
FACTOR = 2.0
MAX_SLOWDOWN = 3.0
MAX_BAD_SHARE = 0.2
PER_LANGUAGE = 3
FEMALE_F0 = 165.0
MAX_BASELINE = 0.3
# Where the pitch estimate lands on the wrong side of FEMALE_F0 (an octave error, or a low female voice): checked
# against the speaker as Piper's voice list names them, by speaker.
GENDER_OVERRIDE = {"nathalie": True, "dmitri": False}
# Firefox's code for the languages Piper names differently (canonicalLanguage in the app).
APP_CODE = {"no": "nb"}
# Languages the app translates into and out of (docs/IDIOMAS.md, qa/language_inventory.py).
TRANSLATABLE = {"ar", "ca", "cs", "da", "de", "el", "en", "es", "eu", "fa", "fi", "fr", "hi", "hu", "id", "is", "it",
                "lv", "ml", "nl", "no", "pl", "ro", "ru", "sk", "sl", "sq", "sr", "sv", "tr", "uk", "ur", "vi", "zh"}
VOICE = re.compile(r"^vits-piper-([a-z]{2,3})_([A-Z]{2})-(.+)-(x_low|low|medium|high)\.tar\.bz2$")
KT = Path(__file__).parent.parent / "app/src/main/java/io/github/fanti1/audiolivre/tts/OtherLanguageVoices.kt"


def load(args):
    rows = [json.loads(l) for l in Path(args.results).read_text(encoding="utf-8").splitlines() if l.strip()]
    baseline = json.loads(Path(args.baseline).read_text(encoding="utf-8"))
    sums = dict(l.split("\t") for l in Path(args.checksums).read_text(encoding="utf-8").splitlines() if "\t" in l)
    sizes = {l.split("\t")[0]: int(l.split("\t")[1]) for l in Path(args.assets).read_text(encoding="utf-8").splitlines()}
    return rows, baseline, sums, sizes


def speaker_of(archive):
    return VOICE.match(archive).group(3)


def judge(rows, baseline):
    faber = next(r for r in rows if "faber" in r["archive"])
    verdicts = []
    for r in rows:
        if "cer" not in r or r["lang"] == "pt":
            continue
        human = baseline.get(r["lang"], {}).get("cer")
        # A baseline this high means Whisper wrote another script than FLEURS (Serbian in Latin letters, for one),
        # not that people are hard to understand: it is no yardstick, and the voice must pass the FLOOR alone.
        if human is not None and human > MAX_BASELINE:
            human = None
        limit = max(FLOOR, FACTOR * human) if human is not None else FLOOR
        slowdown = r["rtf"] / faber["rtf"]
        reasons = []
        if r["cer"] > limit:
            reasons.append(f"CER {r['cer']:.3f} > {limit:.3f}")
        if slowdown > MAX_SLOWDOWN:
            reasons.append(f"{slowdown:.1f}x mais lenta que o Faber")
        if r["bad_sentences"] > MAX_BAD_SHARE * r["n"]:
            reasons.append(f"{r['bad_sentences']}/{r['n']} frases ruins")
        verdicts.append(dict(r, human=human, limit=limit, slowdown=slowdown, reasons=reasons,
                             pace=min(max(r["audio_seconds"] / faber["audio_seconds"], 0.75), 1.6),
                             female=GENDER_OVERRIDE.get(speaker_of(r["archive"]), (r.get("f0") or 0) > FEMALE_F0)))
    return faber, verdicts


def choose(verdicts):
    by_lang = {}
    for v in verdicts:
        by_lang.setdefault(v["lang"], []).append(v)
    chosen = {}
    for lang, vs in sorted(by_lang.items()):
        ok = sorted((v for v in vs if not v["reasons"]), key=lambda v: v["cer"])
        if not ok or lang not in TRANSLATABLE:
            continue
        keep = [ok[0]]
        other = next((v for v in ok[1:] if v["female"] != ok[0]["female"]), None)
        if other:
            keep.append(other)
        for v in ok[1:]:
            if len(keep) >= PER_LANGUAGE:
                break
            if v not in keep:
                keep.append(v)
        chosen[lang] = keep
    return chosen


def kotlin(chosen, sums, sizes):
    used = set()
    lines = []
    for lang, vs in chosen.items():
        for v in vs:
            _, region, speaker, quality = VOICE.match(v["archive"]).groups()
            base = f"{lang}-{speaker.lower().replace('_', '-')}"
            vid = base if base not in used else f"{base}-{region.lower()}"
            used.add(vid)
            name = " ".join(p.capitalize() for p in speaker.replace("-", "_").split("_") if p)
            lines.append(
                f'        VoiceModel(\n'
                f'            id = "{vid}", displayName = "{name}", description = "",\n'
                f'            archiveName = "{v["archive"]}", approxSizeMb = {round(sizes[v["archive"]] / 1e6)}, '
                f'sampleRate = {v["sample_rate"]},\n'
                f'            gender = VoiceGender.{"FEMALE" if v["female"] else "MALE"}, pace = {v["pace"]:.2f}f,\n'
                f'            language = "{APP_CODE.get(lang, lang)}", region = "{region}",\n'
                f'            sha256 = "{sums[v["archive"]]}",\n'
                f'        ),  // CER {v["cer"]:.3f} (human {v["human"] if v["human"] is None else round(v["human"], 3)})'
            )
    body = "\n".join(lines)
    return f'''package io.github.fanti1.audiolivre.tts

// Generated by qa/voice_catalog.py from the measurements of qa/voice_bakeoff_multi.py and qa/whisper_baseline.py
// (docs/IDIOMAS.md): for each language, the voices Whisper understood almost as well as native speakers, best
// first. Edit the script, not this file.
object OtherLanguageVoices {{
    val ALL: List<VoiceModel> = listOf(
{body}
    )
}}
'''


def report(faber, verdicts, chosen, baseline):
    out = ["| idioma | CER humano | limite | voz | CER | ritmo | tom | resultado |", "|---|---|---|---|---|---|---|---|"]
    for v in sorted(verdicts, key=lambda v: (v["lang"], v["cer"])):
        picked = any(v is c for c in chosen.get(v["lang"], []))
        human = "—" if v["human"] is None else f"{v['human']:.3f}"
        result = "**escolhida**" if picked else ("aprovada" if not v["reasons"] else "; ".join(v["reasons"]))
        name = v["archive"].removeprefix("vits-piper-").removesuffix(".tar.bz2")
        out.append(f"| {v['lang']} | {human} | {v['limit']:.3f} | {name} | {v['cer']:.3f} | {v['pace']:.2f} | "
                   f"{'F' if v['female'] else 'M'} {v.get('f0') or 0:.0f} Hz | {result} |")
    langs = sorted(chosen)
    out.append("")
    out.append(f"Faber (referência, pt): CER {faber['cer']:.3f}, humano pt {baseline.get('pt', {}).get('cer', 0):.3f}.")
    out.append(f"**Idiomas aprovados ({len(langs)}):** {', '.join(langs)}.")
    rejected = sorted({v['lang'] for v in verdicts} - set(langs))
    out.append(f"**Fora por enquanto:** {', '.join(rejected) or 'nenhum'}.")
    return "\n".join(out)


def main():
    ap = argparse.ArgumentParser()
    for a in ("results", "baseline", "checksums", "assets"):
        ap.add_argument(f"--{a}", required=True)
    ap.add_argument("--report")
    args = ap.parse_args()
    rows, baseline, sums, sizes = load(args)
    faber, verdicts = judge(rows, baseline)
    chosen = choose(verdicts)
    KT.write_text(kotlin(chosen, sums, sizes), encoding="utf-8", newline="\n")
    text = report(faber, verdicts, chosen, baseline)
    if args.report:
        Path(args.report).write_text(text + "\n", encoding="utf-8")
    print(text)


if __name__ == "__main__":
    main()
