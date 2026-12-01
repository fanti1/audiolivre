"""'Open with Audiolivre' end to end, on the emulator: a book tapped in Android's Files app opens in the reader,
lands in the library, and still opens after the app is killed (when the Files app's temporary permission is gone).

    python qa/open_with_check.py [--apk app/build/outputs/apk/debug/app-debug.apk]
"""
import argparse
import re
import time
from pathlib import Path

import screenshots as s

ROOT = Path(__file__).parent.parent
BOOKS = [Path.home() / "qa-models" / "foreign-books" / "Pride and Prejudice.epub",
         ROOT / "app/src/androidTest/assets/dom_casmurro.pdf"]
PAGE = r"(Página|Page) \d+ (de|of) \d+"


def wait_page(timeout=900):
    deadline = time.time() + timeout
    while time.time() < deadline:
        nodes = s.dump()
        if s.find(PAGE, nodes):
            return True
        # An English book on a Portuguese phone asks first: hear it in the original, no download of a translator.
        original = s.find(r"Ouvir no original, em .*", nodes)
        if original:
            s.tap(original)
            s.tap(s.wait_for(r"Abrir sem traduzir"))
        tip = s.find(r"^(Got it|Entendi|OK)$", nodes)
        if tip:
            s.tap(tip)
        time.sleep(3)
    return False


def open_in_files(name):
    s.shell("am force-stop com.google.android.documentsui")
    s.shell("am start -a android.intent.action.VIEW -t vnd.android.document/root "
            "-d content://com.android.providers.downloads.documents/root/downloads")
    # The grid cuts long names ("Pride and Prej…"): the start of the name is enough.
    s.tap(s.wait_for(re.escape(name[:12]) + ".*", timeout=30))
    # With another app able to open the type (the Drive PDF viewer), Android asks: "Abrir com Audiolivre", "Só uma
    # vez" / "Sempre". "Sempre" is what makes Audiolivre the default; the check answers "Só uma vez".
    time.sleep(2)
    once = s.find(r"(Só uma vez|Just once)")
    if once:
        if not s.find(r"(Abrir com|Open with) Audiolivre"):
            s.tap(s.wait_for(r"Audiolivre"))
        s.tap(s.wait_for(r"(Só uma vez|Just once)"))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--apk", type=Path, default=ROOT / "app/build/outputs/apk/debug/app-debug.apk")
    args = ap.parse_args()
    s.wait_boot()
    s.adb("uninstall", s.PACKAGE, check=False)
    s.adb("install", "-g", str(args.apk))
    results = []
    for book in BOOKS:
        s.adb("push", str(book), f"{s.DEVICE_DIR}/{book.name}")
        # Newest first in the Files app, and a pushed file keeps its old date.
        s.shell(f"touch '{s.DEVICE_DIR}/{book.name}'")
        s.shell(f"am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d 'file://{s.DEVICE_DIR}/{book.name}'")
        open_in_files(book.name)
        opened = wait_page()
        s.back()
        s.wait_for(r"(Biblioteca|Library)", timeout=30)
        # A PDF or EPUB is shelved under its own title ("Dom Casmurro"), not the file name.
        in_library = bool(s.find(re.escape(book.stem) + ".*") or s.find(r"(Dom Casmurro|Pride and Prejudice)"))
        results.append((book.name, opened, in_library))

    # The Files app's grant lives only as long as the app's process; after a kill, only a kept copy still reads.
    s.shell(f"am force-stop {s.PACKAGE}")
    s.shell(f"am start -n {s.PACKAGE}/.ui.LibraryActivity")
    s.wait_for(r"(Biblioteca|Library|Pular|Skip)")
    s.skip_tutorial()
    s.wait_for(r"(Biblioteca|Library)")
    for name, opened, in_library in results:
        title = s.find(re.escape(Path(name).stem) + ".*") or s.find(r"Dom Casmurro.*|Pride and Prejudice.*")
        reopened = False
        if title:
            s.tap(title)
            reopened = wait_page(timeout=120)
            s.back()
            s.wait_for(r"(Biblioteca|Library)")
        ok = opened and in_library and reopened
        print(f"{'PASS' if ok else 'FAIL'}  {name}: opened from Files={opened}, in the library={in_library}, "
              f"reopened after the app was killed={reopened}")


if __name__ == "__main__":
    main()
