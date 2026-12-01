"""Screenshots of the first-use tutorial and of the player outside the app, for the README.

    python qa/tutorial_screens.py [--avd audiolivre] [--apk app/build/outputs/apk/debug/app-debug.apk]

Saves docs/screenshots/tutorial-1.png ... tutorial-5.png and notificacao.png. With Android's animations off (as
prepare_device leaves them), each tutorial picture stands still on its most telling moment, which is what the
README shows; the app itself animates them.
"""

import argparse
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import screenshots as s  # noqa: E402

OUT = s.ROOT / "docs" / "screenshots"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--avd", default="audiolivre")
    parser.add_argument("--apk", type=Path, default=s.ROOT / "app/build/outputs/apk/debug/app-debug.apk")
    args = parser.parse_args()

    book = next(b for b in s.prepare_books() if b.name.startswith("Dom Casmurro"))
    s.ensure_device(args.avd)
    s.wait_boot()
    s.prepare_device()
    s.adb("install", "-r", "-g", str(args.apk))
    s.shell(f"am force-stop {s.PACKAGE}")
    s.shell(f"pm clear {s.PACKAGE}")
    s.shell(f"pm grant {s.PACKAGE} android.permission.POST_NOTIFICATIONS")
    s.shell("am force-stop com.google.android.documentsui")
    s.shell(f"am start -n {s.PACKAGE}/.ui.LibraryActivity")
    s.wait_for(r"Pular")
    for step in range(1, 6):
        time.sleep(2)
        s.screenshot(f"tutorial-{step}", OUT)
        if step < 5:
            s.tap(s.wait_for(r"Próximo"))
    s.tap(s.wait_for(r"Começar"))
    s.wait_for(r"(Biblioteca|Adicionar livro)")

    width, height = s.screen_size()
    s.add_book(book)
    s.tap(s.wait_for(r"Dom Casmurro, .*"))
    s.wait_reader()
    s.show_controls(width, height)
    s.tap(s.wait_for(r"Sumário"))
    time.sleep(1)
    s.tap(s.wait_for(r"(I — )?Do titulo\.?"))
    s.wait_reader()
    s.play_for(9, width, height)
    s.shell("cmd statusbar expand-settings")
    time.sleep(3)
    s.screenshot("notificacao", OUT)
    s.shell("cmd statusbar collapse")
    time.sleep(1)
    s.demo_mode()
    s.pause(width, height)


if __name__ == "__main__":
    main()
