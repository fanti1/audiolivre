"""Records the previews of the other-language voices (tts/OtherLanguageVoices.kt), as qa/make_voice_samples.py
does for the Brazilian ones: each voice reads one FLORES sentence of its language at the app's pace and noise
scales, saved as assets/voice_samples/<id>.ogg. FLORES-200 is CC BY-SA 4.0 (credited on the About screen).

    venv-qa\\Scripts\\python qa/make_voice_samples_multi.py --flores <flores200_dataset dir> --work <dir>
"""
import argparse
import re
import subprocess
import tempfile
from pathlib import Path

import numpy as np

import listen_check as lc
import voice_bakeoff_multi as bake

ROOT = Path(__file__).parent.parent
KT = ROOT / "app/src/main/java/io/github/fanti1/audiolivre/tts/OtherLanguageVoices.kt"
ASSETS = ROOT / "app/src/main/assets/voice_samples"
BASE_SPEED = 0.70  # VoiceCast.BASE_SPEED
ENTRY = re.compile(r'id = "([^"]+)".*?archiveName = "([^"]+)".*?pace = ([\d.]+)f.*?language = "([^"]+)"', re.S)
PIPER_CODE = {"nb": "no"}


def sample_sentence(flores, lang, indices):
    """A middle-length sentence, the same line in every language."""
    for i in indices:
        en = bake.sentences(flores, "en", [i])[0]
        if 70 <= len(en) <= 130:
            return bake.sentences(flores, lang, [i])[0]
    return bake.sentences(flores, lang, indices[:1])[0]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--flores", required=True)
    ap.add_argument("--work", required=True)
    args = ap.parse_args()
    work = Path(args.work)
    work.mkdir(parents=True, exist_ok=True)
    indices = bake.common_indices(args.flores, 60)
    for vid, archive, pace, lang in ENTRY.findall(KT.read_text(encoding="utf-8")):
        out = ASSETS / f"{vid}.ogg"
        if out.exists():
            continue
        text = sample_sentence(args.flores, PIPER_CODE.get(lang, lang), indices)
        d = bake.fetch(archive, work)
        tts = bake.make_tts(d, work / "espeak-ng-data")
        gen = lc.sherpa_onnx.GenerationConfig()
        gen.sid = 0
        gen.speed = BASE_SPEED * float(pace)
        result = tts.generate(text, gen)
        audio = lc.trim_silence(np.asarray(result.samples, dtype=np.float32), result.sample_rate)
        wav = Path(tempfile.gettempdir()) / f"{vid}.wav"
        lc.save_wav(wav, audio, result.sample_rate)
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-ac", "1", "-c:a", "libvorbis",
                        "-q:a", "2", str(out)], check=True)
        wav.unlink()
        print(f"{out.name}: {len(audio) / result.sample_rate:.1f}s, {out.stat().st_size // 1024} KB", flush=True)
        del tts


if __name__ == "__main__":
    main()
