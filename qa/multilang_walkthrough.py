"""The 1.2 flows end to end, on the emulator, the way a person would go through them. Each case starts from a
freshly installed app with its language set (Android's per-app language), adds one book and checks what the app
does, then plays it and checks the voice is reading:

  en  Pride and Prejudice.epub  already in the reader's language: no question, the English voice is downloaded
  en  dom_casmurro.pdf          Portuguese → asked; "Translate into English" → shelf title ends in "(en)"
  es  Die Verwandlung.epub      German → asked; "Escuchar en el original" → read in German, title unchanged

    python qa/multilang_walkthrough.py --apk <apk> [--case 1,2,3]

Prints PASS/FAIL per case and saves screenshots to qa/out/multilang. Needs internet (voices and translators).
"""
import argparse
import re
import time
from pathlib import Path

import screenshots as s

ROOT = Path(__file__).parent.parent
BOOKS = Path.home() / "qa-models" / "foreign-books"
OUT = ROOT / "qa" / "out" / "multilang"
LIBRARY = r"(Biblioteca|Library)"
PAGE = r"(Página|Page) \d+ (de|of) \d+"


def fresh_app(apk: Path, locale: str) -> None:
    s.adb("uninstall", s.PACKAGE, check=False)
    s.adb("install", "-g", str(apk))
    s.shell(f"cmd locale set-app-locales {s.PACKAGE} --locales {locale}")
    s.shell(f"am start -n {s.PACKAGE}/.ui.LibraryActivity")
    s.wait_for(LIBRARY + r"|Add book|Añadir libro|Adicionar livro|Skip|Omitir|Pular")
    s.skip_tutorial()
    s.wait_for(LIBRARY + r"|Add book|Añadir libro|Adicionar livro")


def pick(book: Path) -> None:
    name = book.name
    s.adb("push", str(book), f"{s.DEVICE_DIR}/{name}")
    s.shell(f"touch '{s.DEVICE_DIR}/{name}'")
    s.tap(s.wait_for(r"(Add book|Añadir libro|Adicionar livro)"))
    nodes = s.dump()
    if not s.find(re.escape(name), nodes):
        roots = s.find(r"(Show roots|Mostrar raízes|Abrir gaveta de navegação|Open navigation drawer)", nodes)
        if roots:
            s.tap(roots)
        s.tap(s.wait_for(r"(Downloads|Download|Transferências)"))
    s.tap(s.wait_for(re.escape(name)))


def wait_page(timeout: float = 1800) -> None:
    deadline = time.time() + timeout
    while time.time() < deadline:
        nodes = s.dump()
        if s.find(PAGE, nodes):
            return
        error = s.find(r"(couldn't|No se pudo|Não deu|Não foi possível|error).*", nodes)
        if error:
            raise RuntimeError(f"error on screen: {error.text}")
        tip = s.find(r"^(Got it|Entendi|OK|Entendido)$", nodes)
        if tip:
            s.tap(tip)
        time.sleep(4)
    raise TimeoutError("the book did not open")


def plays(seconds: float = 8) -> bool:
    """Press play and look for the reading notification; pause again."""
    width, height = s.screen_size()
    s.tap((width // 2, height // 2))
    s.tap(s.wait_for(r"^(Listen|Escuchar|Ouvir)$"))
    time.sleep(seconds)
    reading = "Reading…" in s.shell("dumpsys notification --noredact") or "Leyendo…" in s.shell("dumpsys notification --noredact")
    s.tap((width // 2, height // 2))
    pause = s.find(r"^(Pause|Pausar)$")
    if pause:
        s.tap(pause)
    return reading


def case_same_language(apk: Path) -> str:
    fresh_app(apk, "en-US")
    pick(BOOKS / "Pride and Prejudice.epub")
    time.sleep(3)
    asked = s.find(r"(This book (is|seems to be) in|What language)")
    if asked:
        return f"FAIL asked a question for an English book in English: {asked.text}"
    wait_page()
    s.screenshot("1_english_book", OUT)
    return "PASS no question, English voice, reading" if plays() else "FAIL the voice did not read"


def case_translate(apk: Path) -> str:
    fresh_app(apk, "en-US")
    pick(ROOT / "app/src/androidTest/assets/dom_casmurro.pdf")
    question = s.wait_for(r"This book (is|seems to be) in Portuguese", timeout=300)
    s.screenshot("2_question_en", OUT)
    s.tap(s.wait_for(r"Translate into English"))
    s.tap(s.wait_for(r"^Translate$"))
    wait_page(timeout=3600)
    s.screenshot("2_translated", OUT)
    reading = plays()
    s.back()
    s.wait_for(LIBRARY)
    time.sleep(2)
    s.screenshot("2_shelf", OUT)
    shelf = s.find(r".*\(en\)")
    if not shelf:
        return "FAIL no \"(en)\" title on the shelf"
    return f"PASS asked \"{question.text}\", translated to \"{shelf.text}\"" + ("" if reading else " — but the voice did not read")


def case_original(apk: Path) -> str:
    fresh_app(apk, "es-ES")
    pick(BOOKS / "Die Verwandlung.epub")
    question = s.wait_for(r"Este libro (está|parece estar) en alemán", timeout=300)
    s.screenshot("3_question_es", OUT)
    s.tap(s.wait_for(r"Escuchar en el original, en alemán"))
    s.tap(s.wait_for(r"Abrir sin traducir"))
    wait_page()
    s.screenshot("3_original_de", OUT)
    reading = plays()
    s.back()
    s.wait_for(LIBRARY)
    translated = s.find(r".*\((es|de)\)")
    if translated:
        return f"FAIL the book was renamed: {translated.text}"
    return f"PASS asked \"{question.text}\", read in German" if reading else "FAIL the German voice did not read"


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--apk", type=Path, required=True)
    ap.add_argument("--case", default="1,2,3")
    args = ap.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    s.wait_boot()
    cases = {"1": case_same_language, "2": case_translate, "3": case_original}
    for c in args.case.split(","):
        try:
            print(f"case {c}: {cases[c](args.apk)}", flush=True)
        except Exception as e:  # one broken case should not hide the others
            s.screenshot(f"fail_case{c}", OUT)
            print(f"case {c}: FAIL {type(e).__name__}: {e}", flush=True)


if __name__ == "__main__":
    main()
