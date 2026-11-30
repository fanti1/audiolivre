"""How well does Whisper understand HUMAN speech in each language? The yardstick for the voice bakeoff.

qa/voice_bakeoff_multi.py scores a voice by Whisper's character error rate (CER) on what the voice said. Part of
that error is Whisper's own: it transcribes Greek or Persian worse than Spanish whoever speaks. FLEURS is the
FLORES sentences read aloud by native speakers, so Whisper's CER on it, with the same settings and the same text
normalization, is the error a perfect voice would still get. A voice is then judged against its language's
baseline, not against English.

Only the start of each language's test archive is downloaded (a .tar.gz streams: the first ~40 MB already hold
dozens of complete recordings).

    venv-qa\\Scripts\\python qa/whisper_baseline.py --out <dir> [--langs el,eu,...]
Writes <dir>/baseline.json: {lang: {"cer": ..., "wer": ..., "n": ...}}.
"""
import argparse
import csv
import io
import json
import re
import subprocess
import struct
import tarfile
from pathlib import Path

import numpy as np

import listen_check as lc
from jiwer import cer, wer
from voice_bakeoff_multi import CHAR_ONLY, WHISPER_LANG, normalize, resample16k

FLEURS = {
    "ar": "ar_eg", "ca": "ca_es", "cs": "cs_cz", "da": "da_dk", "de": "de_de", "el": "el_gr", "en": "en_us",
    "es": "es_419", "fa": "fa_ir", "fi": "fi_fi", "fr": "fr_fr", "hi": "hi_in", "hu": "hu_hu", "id": "id_id",
    "is": "is_is", "it": "it_it", "lv": "lv_lv", "ml": "ml_in", "nl": "nl_nl", "no": "nb_no", "pl": "pl_pl",
    "pt": "pt_br", "ro": "ro_ro", "ru": "ru_ru", "sk": "sk_sk", "sl": "sl_si", "sr": "sr_rs", "sv": "sv_se",
    "tr": "tr_tr", "uk": "uk_ua", "ur": "ur_pk", "vi": "vi_vn", "zh": "cmn_hans_cn",
}
BASE = "https://huggingface.co/datasets/google/fleurs/resolve/main/data/"


def fetch(code, work, megabytes):
    d = work / code
    d.mkdir(parents=True, exist_ok=True)
    tsv = d / "test.tsv"
    if not tsv.exists():
        subprocess.run(["curl", "-sfL", "-o", str(tsv), BASE + f"{code}/test.tsv"], check=True)
    part = d / "head.tar.gz"
    if not part.exists():
        subprocess.run(["curl", "-sL", "-r", f"0-{megabytes * 1_000_000}", "-o", str(part), BASE + f"{code}/audio/test.tar.gz"], check=True)
    audio = {}
    try:
        with tarfile.open(part, "r|gz") as t:
            for member in t:
                if member.isfile() and member.name.endswith(".wav"):
                    audio[Path(member.name).name] = t.extractfile(member).read()
    except (tarfile.ReadError, EOFError, OSError):
        pass  # the cut-off end of the partial archive
    rows = list(csv.reader(tsv.open(encoding="utf-8"), delimiter="\t", quoting=csv.QUOTE_NONE))
    return [(audio[r[1]], r[2]) for r in rows if len(r) > 2 and r[1] in audio]


def read_wav(data):
    """FLEURS stores 32-bit float WAVs at 16 kHz, which the wave module refuses: read the RIFF chunks directly."""
    pos, fmt, sr, samples = 12, None, None, None
    while pos + 8 <= len(data):
        cid, size = data[pos:pos + 4], struct.unpack("<I", data[pos + 4:pos + 8])[0]
        body = data[pos + 8:pos + 8 + size]
        if cid == b"fmt ":
            fmt, channels, sr = struct.unpack("<HHI", body[:8])
            bits = struct.unpack("<H", body[14:16])[0]
        elif cid == b"data":
            if fmt == 3:
                samples = np.frombuffer(body, dtype=np.float32 if bits == 32 else np.float64).astype(np.float32)
            else:
                samples = np.frombuffer(body, dtype=np.int16).astype(np.float32) / 32768.0
            samples = samples.reshape(-1, channels).mean(axis=1)
        pos += 8 + size + (size & 1)
    return resample16k(samples, sr)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True)
    ap.add_argument("--langs", default=",".join(FLEURS))
    ap.add_argument("--count", type=int, default=30)
    ap.add_argument("--megabytes", type=int, default=40)
    args = ap.parse_args()
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    result_path = out / "baseline.json"
    results = json.loads(result_path.read_text(encoding="utf-8")) if result_path.exists() else {}
    whisper = lc.WhisperModel("large-v3", device="cuda", compute_type="float16")
    for lang in args.langs.split(","):
        if lang in results or lang not in FLEURS:
            continue
        try:
            pairs = fetch(FLEURS[lang], out / "audio", args.megabytes)
        except subprocess.CalledProcessError:
            print(f"{lang}: no FLEURS data", flush=True)
            continue
        pairs = [(a, t) for a, t in pairs if not re.search(r"\d", t)][: args.count]
        refs, hyps = [], []
        for wav_bytes, text in pairs:
            audio = read_wav(wav_bytes)
            segs, _ = whisper.transcribe(audio, language=WHISPER_LANG.get(lang, lang), beam_size=5,
                                         condition_on_previous_text=False, vad_filter=False)
            refs.append(normalize(text))
            hyps.append(normalize(" ".join(s.text for s in segs)))
        if not refs:
            print(f"{lang}: no usable recordings", flush=True)
            continue
        if lang in CHAR_ONLY:
            c, w = cer([r.replace(" ", "") for r in refs], [h.replace(" ", "") for h in hyps]), None
        else:
            c, w = cer(refs, hyps), wer(refs, hyps)
        results[lang] = {"cer": c, "wer": w, "n": len(refs)}
        result_path.write_text(json.dumps(results, indent=1), encoding="utf-8")
        print(f"{lang}: human CER {c:.3f} over {len(refs)}", flush=True)


if __name__ == "__main__":
    main()
