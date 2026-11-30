"""Phase 1 of the multilingual update: which Piper voice speaks each language best, and is any good enough?

For every candidate language (docs/IDIOMAS.md) it takes up to --per-lang full-precision voices, makes each one
read the same FLORES-200 devtest sentences (professional human translations of one English text, so every
language reads the same content), transcribes the audio with Whisper large-v3 on the GPU with the language
forced, and measures the character error rate (CER) and word error rate (WER) against the text.

Sentences with digits are left out: Whisper writes numbers as digits or words at random, which would hide the
voice's own quality. Number reading is tested on its own later.

The noise scales are the app's (VoiceModel.kt), so this hears what the app would play.

    venv-qa\\Scripts\\python qa/voice_bakeoff_multi.py --assets tts_assets.tsv --flores <flores200_dataset dir> --out <dir>

Writes <out>/results.jsonl (one line per voice) and <out>/report.md. Voice archives are deleted after scoring
unless --keep; WAVs of the first 3 sentences are kept for listening.
"""
import argparse
import json
import os
import re
import shutil
import tarfile
import time
import unicodedata
import urllib.request
from pathlib import Path

import numpy as np

import listen_check as lc  # adds the CUDA DLLs; imports sherpa_onnx / faster_whisper / jiwer
from jiwer import cer, wer

sherpa_onnx = lc.sherpa_onnx
RELEASE = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/"
VOICE = re.compile(r"^vits-piper-([a-z]{2,3})_([A-Z]{2})-(.+)-(x_low|low|medium|high)\.tar\.bz2$")

FLORES = {
    "ar": "arb_Arab", "ca": "cat_Latn", "cs": "ces_Latn", "da": "dan_Latn", "de": "deu_Latn", "el": "ell_Grek",
    "en": "eng_Latn", "es": "spa_Latn", "eu": "eus_Latn", "fa": "pes_Arab", "fi": "fin_Latn", "fr": "fra_Latn",
    "hi": "hin_Deva", "hu": "hun_Latn", "id": "ind_Latn", "is": "isl_Latn", "it": "ita_Latn", "lv": "lvs_Latn",
    "ml": "mal_Mlym", "nl": "nld_Latn", "no": "nob_Latn", "pl": "pol_Latn", "pt": "por_Latn", "ro": "ron_Latn",
    "ru": "rus_Cyrl", "sk": "slk_Latn", "sl": "slv_Latn", "sq": "als_Latn", "sr": "srp_Cyrl", "sv": "swe_Latn",
    "tr": "tur_Latn", "uk": "ukr_Cyrl", "ur": "urd_Arab", "vi": "vie_Latn", "zh": "zho_Hans",
}
# Whisper's own name where it differs; Chinese is scored by characters only (no spaces between words).
WHISPER_LANG = {"no": "no"}
CHAR_ONLY = {"zh"}
# Voices trained to imitate a fictional character from a commercial game: never shipped, so never scored.
EXCLUDED_SPEAKERS = {"glados", "glados_turret"}
# Faber is the narrator the app already ships: scoring it calibrates what "good" means for every other language.
ALWAYS = {"pt": ["vits-piper-pt_BR-faber-medium.tar.bz2"]}
QUALITY_RANK = {"high": 0, "medium": 1, "low": 2, "x_low": 3}


def pick_voices(assets_tsv, lang, per_lang):
    found = []
    for line in Path(assets_tsv).read_text(encoding="utf-8").splitlines():
        name = line.split("\t")[0]
        m = VOICE.match(name)
        if m and m.group(1) == lang and m.group(3) not in EXCLUDED_SPEAKERS:
            found.append((QUALITY_RANK[m.group(4)], name, m.group(3)))
    found.sort()
    good = [f for f in found if f[0] <= 1] or found
    # One take per speaker, best quality first, so a cap keeps variety instead of three sizes of one voice.
    chosen, speakers = list(ALWAYS.get(lang, [])), set()
    for _, name, speaker in good:
        if speaker in speakers or name in chosen:
            continue
        speakers.add(speaker)
        chosen.append(name)
    return chosen[:per_lang + len(ALWAYS.get(lang, []))]


def common_indices(flores_dir, count):
    """FLORES lines are aligned across languages: line i is the same sentence everywhere. Taking the same lines in
    every language makes the voices read the same content, so their durations compare: a voice that needs more
    time than Faber for the same sentences reads slower, and gets a higher pace (VoiceModel.pace)."""
    files = {lang: (Path(flores_dir) / "devtest" / f"{code}.devtest").read_text(encoding="utf-8").splitlines()
             for lang, code in FLORES.items()}
    chosen = []
    for i in range(len(files["en"])):
        lines = [f[i] for f in files.values()]
        if any(re.search(r"\d", s) for s in lines) or not (30 <= len(files["en"][i]) <= 200):
            continue
        chosen.append(i)
        if len(chosen) == count:
            break
    return chosen


def sentences(flores_dir, lang, indices):
    lines = (Path(flores_dir) / "devtest" / f"{FLORES[lang]}.devtest").read_text(encoding="utf-8").splitlines()
    return [lines[i].strip() for i in indices]


def median_f0(audio, sr):
    """Median pitch of the voiced frames, by autocorrelation: enough to tell a low voice from a high one."""
    frame = int(0.04 * sr)
    lo, hi = int(sr / 400), int(sr / 70)
    f0s = []
    for start in range(0, len(audio) - frame, frame):
        x = audio[start:start + frame]
        if np.sqrt(np.mean(x * x)) < 0.02:
            continue
        x = x - x.mean()
        ac = np.correlate(x, x, mode="full")[frame - 1:]
        if ac[0] <= 0:
            continue
        lag = lo + int(np.argmax(ac[lo:hi]))
        if ac[lag] / ac[0] > 0.5:
            f0s.append(sr / lag)
    return float(np.median(f0s)) if f0s else None


def normalize(text):
    text = unicodedata.normalize("NFKC", text).lower()
    text = "".join(c if unicodedata.category(c)[0] in "LNM" or c.isspace() else " " for c in text)
    return " ".join(text.split())


def fetch(archive, work):
    dest = work / archive.removesuffix(".tar.bz2")
    if (dest / ".ok").exists():
        return dest
    tmp = work / archive
    urllib.request.urlretrieve(RELEASE + archive, tmp)
    with tarfile.open(tmp, "r:bz2") as t:
        t.extractall(work, filter="data")
    tmp.unlink()
    (dest / ".ok").touch()
    return dest


def make_tts(voice_dir, shared_data):
    """Like the app: every voice reads with ONE espeak-ng data folder. espeak-ng is initialised once per process
    with the first folder it is given, so a per-voice folder that gets deleted silences every later voice."""
    if not shared_data.exists():
        shutil.copytree(voice_dir / "espeak-ng-data", shared_data)
    vits = sherpa_onnx.OfflineTtsVitsModelConfig(model=str(next(voice_dir.glob("*.onnx"))), tokens=str(voice_dir / "tokens.txt"),
                                                 data_dir=str(shared_data), noise_scale=lc.NOISE_SCALE,
                                                 noise_scale_w=lc.NOISE_SCALE_W)
    return sherpa_onnx.OfflineTts(sherpa_onnx.OfflineTtsConfig(
        model=sherpa_onnx.OfflineTtsModelConfig(vits=vits, num_threads=4), silence_scale=1.0))


def synth(tts, text):
    gen = sherpa_onnx.GenerationConfig()
    gen.sid = 0
    gen.speed = 1.0
    gen.silence_scale = 1.0
    audio = tts.generate(text, gen)
    return np.asarray(audio.samples, dtype=np.float32), audio.sample_rate


def resample16k(audio, sr):
    if sr == 16000:
        return audio
    n = int(len(audio) * 16000 / sr)
    return np.interp(np.linspace(0, len(audio) - 1, n), np.arange(len(audio)), audio).astype(np.float32)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--assets", required=True)
    ap.add_argument("--flores", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--langs", default=",".join(FLORES))
    ap.add_argument("--per-lang", type=int, default=4)
    ap.add_argument("--count", type=int, default=30)
    ap.add_argument("--keep", action="store_true")
    args = ap.parse_args()

    out = Path(args.out)
    work = out / "voices"
    work.mkdir(parents=True, exist_ok=True)
    results_path = out / "results.jsonl"
    done = set()
    if results_path.exists():
        done = {json.loads(l)["archive"] for l in results_path.read_text(encoding="utf-8").splitlines() if l.strip()}

    whisper = lc.WhisperModel("large-v3", device="cuda", compute_type="float16")
    indices = common_indices(args.flores, args.count)
    for lang in args.langs.split(","):
        texts = sentences(args.flores, lang, indices)
        for archive in pick_voices(args.assets, lang, args.per_lang):
            if archive in done:
                continue
            t0 = time.time()
            try:
                d = fetch(archive, work)
                tts = make_tts(d, out / "espeak-ng-data")
            except Exception as e:  # a broken archive is a finding, not a crash
                print(f"{archive}: FAILED {e}", flush=True)
                with results_path.open("a", encoding="utf-8") as f:
                    f.write(json.dumps({"lang": lang, "archive": archive, "error": str(e)}, ensure_ascii=False) + "\n")
                continue
            refs, hyps, synth_s, audio_s, f0s = [], [], 0.0, 0.0, []
            for i, text in enumerate(texts):
                s0 = time.time()
                audio, sr = synth(tts, text)
                synth_s += time.time() - s0
                audio_s += len(audio) / sr
                f0 = median_f0(audio, sr)
                if f0:
                    f0s.append(f0)
                if i < 3:
                    lc.save_wav(out / f"{archive.removesuffix('.tar.bz2')}_{i}.wav", audio, sr)
                segs, _ = whisper.transcribe(resample16k(audio, sr), language=WHISPER_LANG.get(lang, lang), beam_size=5,
                                             condition_on_previous_text=False, vad_filter=False)
                refs.append(normalize(text))
                hyps.append(normalize(" ".join(s.text for s in segs)))
            if lang in CHAR_ONLY:
                refs_c = [r.replace(" ", "") for r in refs]
                hyps_c = [h.replace(" ", "") for h in hyps]
                c, w = cer(refs_c, hyps_c), None
            else:
                c, w = cer(refs, hyps), wer(refs, hyps)
            per = [cer(r, h) if r else 0 for r, h in zip(refs, hyps)]
            row = {"lang": lang, "archive": archive, "cer": c, "wer": w, "rtf": synth_s / max(audio_s, 1e-6),
                   "audio_seconds": audio_s, "f0": float(np.median(f0s)) if f0s else None,
                   "sample_rate": sr, "bad_sentences": sum(p > 0.2 for p in per), "n": len(texts),
                   "worst": sorted(zip(per, refs, hyps), reverse=True)[:3], "seconds": time.time() - t0}
            with results_path.open("a", encoding="utf-8") as f:
                f.write(json.dumps(row, ensure_ascii=False) + "\n")
            print(f"{lang} {archive}: CER {c:.3f} WER {w if w is None else round(w, 3)} rtf {row['rtf']:.3f}", flush=True)
            del tts
            if not args.keep:
                shutil.rmtree(d, ignore_errors=True)
    write_report(results_path, out / "report.md")


def write_report(results_path, report_path):
    rows = [json.loads(l) for l in results_path.read_text(encoding="utf-8").splitlines() if l.strip()]
    by_lang = {}
    for r in rows:
        by_lang.setdefault(r["lang"], []).append(r)
    lines = ["| idioma | melhor voz | CER | WER | frases ruins | outras vozes (CER) |", "|---|---|---|---|---|---|"]
    for lang in sorted(by_lang):
        ok = sorted((r for r in by_lang[lang] if "cer" in r), key=lambda r: r["cer"])
        if not ok:
            lines.append(f"| {lang} | (falhou) | | | | |")
            continue
        b = ok[0]
        others = ", ".join(f"{r['archive'].removeprefix('vits-piper-').removesuffix('.tar.bz2')} {r['cer']:.3f}" for r in ok[1:])
        w = "" if b["wer"] is None else f"{b['wer']:.3f}"
        lines.append(f"| {lang} | {b['archive'].removeprefix('vits-piper-').removesuffix('.tar.bz2')} | {b['cer']:.3f} | {w} | "
                     f"{b['bad_sentences']}/{b['n']} | {others} |")
    report_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
