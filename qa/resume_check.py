"""Checks, on an Android emulator, the places where the reading should pick up again and the player outside the
app (notification and lock screen): the cases qa/position_check.py does not cover.

    python qa/resume_check.py [--avd audiolivre] [--apk app/build/outputs/apk/debug/app-debug.apk] [--repeat 3]

Same needs as position_check.py (it borrows its helpers): a debuggable APK. Each check prints PASS or FAIL with the
numbers behind it; --repeat runs everything again from a cleared app and sums up. Screenshots go to qa/out/resume/.

    1. leafing ahead while it reads, then pausing there: play goes on from where the voice stopped
    2. "Ler a partir daqui" while it reads, and the app killed a moment later: it reopens on the sentence chosen
    3. the screen locked while it reads: the reading and the saved position go on, and it resumes where it was
    4. back to the library while it reads, then the book again: the reading goes on, never back
    5. the player in the notification and on the lock screen shows the sentence being read
    6. a tap on the player opens the book

Not covered: paused, the app ended by Android for memory. Android then takes the player off the lock screen and the
notifications (the app offers no media resumption), and the book reopens where it stopped when the app is opened.

The voice's place is read from the app's media session (the sentence number the notification and the lock screen
get), and the saved one from the app's own file.
"""

import argparse
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import position_check as p  # noqa: E402
import screenshots as s  # noqa: E402

PACKAGE = s.PACKAGE
OUT = s.ROOT / "qa" / "out" / "resume"
check = p.check


def media_session() -> tuple[int | None, str | None]:
    """The sentence the session says is being read, and the title it gives the player."""
    dump = s.shell("dumpsys media_session")
    at = dump.find(f"package={PACKAGE}")
    if at < 0:
        return None, None
    block = dump[at:at + 3000]
    position = re.search(r"state=PlaybackState \{state=\w+\(\d+\), position=(\d+)", block)
    description = re.search(r"metadata: size=\d+, description=(.*)", block)
    return (
        int(position.group(1)) if position else None,
        description.group(1).strip() if description else None,
    )


def sentence_now() -> int | None:
    return media_session()[0]


def tap_play(width: int, height: int) -> None:
    s.show_controls(width, height)
    s.tap(s.wait_for(r"Ouvir"))


def resumes_where_paused(width: int, height: int) -> tuple[bool, str]:
    """Paused: does play start on the sentence the reading stopped on? Leaves it playing."""
    p.ensure_paused(width, height)
    time.sleep(1)
    stopped = sentence_now()
    tap_play(width, height)
    time.sleep(1.2)
    started = sentence_now()
    p.hide_controls(width, height)
    return stopped is not None and started == stopped, f"stopped on sentence {stopped}, play started on {started}"


def back_to_reader() -> None:
    s.shell("cmd statusbar collapse")
    s.shell(f"am start -n {PACKAGE}/.ui.LibraryActivity")
    time.sleep(2)
    if not s.find(r"Página \d+ de \d+"):
        s.wait_for(r"(Biblioteca|Adicionar livro)")
        p.open_book()


# --- checks -------------------------------------------------------------------------------------------------

def pause_away_then_play(width: int, height: int) -> None:
    if not p.is_playing():
        tap_play(width, height)
    p.hide_controls(width, height)
    time.sleep(5)
    reading = sentence_now()
    p.swipe_page(width, height, forward=True)
    p.swipe_page(width, height, forward=True)
    s.pause(width, height)
    time.sleep(1.5)
    paused = sentence_now()
    stored = p.saved_offset()
    s.screenshot("paused-away", OUT)
    p.hide_controls(width, height)
    tap_play(width, height)
    time.sleep(1.2)
    started = sentence_now()
    time.sleep(3)
    after = p.saved_offset()
    p.hide_controls(width, height)
    check(
        "leafing ahead while it reads, then pausing there: play goes on where the voice stopped",
        paused is not None and started == paused,
        f"voice on sentence {reading}, paused on {paused} (saved offset {stored}); play started on {started}, "
        f"saved offset {after} a few seconds later",
    )


def seek_then_killed(width: int, height: int) -> None:
    if not p.is_playing():
        tap_play(width, height)
    p.hide_controls(width, height)
    time.sleep(3)
    before = p.saved_offset()
    # The next page, while the voice stays on this one, then "Ler a partir daqui" on it.
    p.swipe_page(width, height, forward=True)
    x, y = width // 2, int(height * 0.6)
    s.shell(f"input swipe {x} {y} {x} {y} 1200")
    time.sleep(1.5)
    s.tap((x, y - int(height * 0.052)))
    time.sleep(0.4)
    s.shell(f"am force-stop {PACKAGE}")
    time.sleep(1.5)
    on_disk = p.saved_offset()
    s.shell(f"am start -n {PACKAGE}/.ui.LibraryActivity")
    s.wait_for(r"(Biblioteca|Adicionar livro)")
    p.open_book()
    time.sleep(2)
    s.screenshot("reopened-after-seek-kill", OUT)
    check(
        "\"Ler a partir daqui\" while it reads, killed a moment later: the chosen sentence is what was saved",
        before is not None and on_disk is not None and on_disk - before > 300,
        f"saved before {before}; sentence chosen on the next page; saved after the kill {on_disk}",
    )


def locked_while_reading(width: int, height: int) -> None:
    if not p.is_playing():
        tap_play(width, height)
    p.hide_controls(width, height)
    time.sleep(2)
    s.shell("input keyevent KEYCODE_SLEEP")
    time.sleep(1)
    asleep = "Asleep" in s.shell("dumpsys power | grep mWakefulness=") or "Dozing" in s.shell("dumpsys power | grep mWakefulness=")
    seen = p.watch_offsets(30)
    playing_locked = p.is_playing()
    s.shell("input keyevent KEYCODE_WAKEUP")
    time.sleep(1)
    s.shell("wm dismiss-keyguard")
    time.sleep(2)
    values = [v for _, v in seen if v is not None]
    moved = sorted(set(values))
    forward = all(b >= a for a, b in zip(values, values[1:])) and len(moved) >= 3
    ok, detail = resumes_where_paused(width, height)
    s.screenshot("after-unlock", OUT)
    check(
        "the screen locked while it reads: it reads on, saves as it goes, and resumes where it was",
        asleep and playing_locked and forward and ok,
        f"screen off={asleep}, playing while locked={playing_locked}, saved while locked {moved}; {detail}",
    )


def back_and_reopen_while_playing(width: int, height: int) -> None:
    if not p.is_playing():
        tap_play(width, height)
    p.hide_controls(width, height)
    time.sleep(2)
    s.back()
    if not s.find(r"Biblioteca"):
        s.back()
    s.wait_for(r"Biblioteca")
    in_library = p.watch_offsets(12)
    playing_outside = p.is_playing()
    before = sentence_now()
    p.open_book()
    time.sleep(2)
    after = sentence_now()
    playing_back = p.is_playing()
    values = [v for _, v in in_library + p.watch_offsets(6) if v is not None]
    never_back = all(b >= a for a, b in zip(values, values[1:]))
    ok, detail = resumes_where_paused(width, height)
    check(
        "back to the library while it reads, then the book again: the reading goes on and never goes back",
        playing_outside and playing_back and never_back and before is not None and after is not None
        and after >= before and ok,
        f"playing in the library={playing_outside}, on reopening={playing_back}; sentence {before} -> {after}; "
        f"saved {sorted(set(values))}; {detail}",
    )


def player_shows_sentence(width: int, height: int) -> None:
    if not p.is_playing():
        tap_play(width, height)
    p.hide_controls(width, height)
    titles = []
    for _ in range(5):
        titles.append(media_session()[1])
        time.sleep(3)
    s.shell("cmd statusbar expand-settings")
    time.sleep(3)
    s.screenshot("player-in-shade", OUT)
    s.shell("cmd statusbar collapse")
    distinct = {t for t in titles if t}
    check(
        "the player in the notification and on the lock screen shows the sentence being read",
        len(distinct) >= 2 and all(not t.startswith("Dom Casmurro,") for t in distinct),
        f"titles seen over 15 s: {list(dict.fromkeys(titles))}",
    )


def player_opens_the_book(width: int, height: int) -> None:
    if not p.is_playing():
        tap_play(width, height)
    s.shell("input keyevent KEYCODE_HOME")
    time.sleep(3)
    s.shell("cmd statusbar expand-settings")
    time.sleep(3)
    # The player's text: the sentence and "Dom Casmurro · <chapter>" now, "Dom Casmurro" alone before.
    target = s.find(r"Dom Casmurro.*")
    if target:
        s.tap(target)
    time.sleep(5)
    # The shade lists the reader's text behind it too: what counts is the window on top.
    focus = s.shell("dumpsys window | grep mCurrentFocus")
    opened = "ReaderActivity" in focus
    playing = p.is_playing()
    s.screenshot("after-tapping-player", OUT)
    check(
        "a tap on the player opens the book, still reading",
        target is not None and opened and playing,
        f"player text found={target is not None}, reader open after the tap={opened}, playing={playing}",
    )
    back_to_reader()


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--avd", default="audiolivre")
    parser.add_argument("--apk", type=Path, default=s.ROOT / "app/build/outputs/apk/debug/app-debug.apk")
    parser.add_argument("--repeat", type=int, default=1, help="runs, each from a freshly cleared app")
    parser.add_argument("--only", nargs="*", help="names of the checks to run")
    args = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)

    book = next(b for b in s.prepare_books() if b.name.startswith("Dom Casmurro"))
    s.ensure_device(args.avd)
    s.wait_boot()
    s.prepare_device()
    s.shell("settings put system accelerometer_rotation 0")
    s.shell("settings put system user_rotation 0")
    s.adb("uninstall", PACKAGE, check=False)
    s.adb("install", "-r", "-g", str(args.apk))
    width, height = s.screen_size()

    steps = [
        pause_away_then_play,
        seek_then_killed,
        locked_while_reading,
        back_and_reopen_while_playing,
        player_shows_sentence,
        player_opens_the_book,
    ]
    if args.only:
        steps = [step for step in steps if step.__name__ in args.only]
    for run in range(args.repeat):
        print(f"\n--- run {run + 1} of {args.repeat}")
        s.shell("cmd statusbar collapse")
        s.shell(f"am force-stop {PACKAGE}")
        s.shell(f"pm clear {PACKAGE}")
        s.shell(f"pm grant {PACKAGE} android.permission.POST_NOTIFICATIONS")
        s.shell("am force-stop com.google.android.documentsui")
        s.open_library()
        s.add_book(book)
        p.open_book()
        p.go_to_first_chapter(width, height)
        for step in steps:
            try:
                step(width, height)
            except Exception as error:  # one broken step must not hide the others' results
                check(step.__name__, False, f"the step itself failed: {error!r}")
                try:
                    s.shell("input keyevent KEYCODE_WAKEUP")
                    s.shell("wm dismiss-keyguard")
                    back_to_reader()
                except Exception:
                    pass

    print("\nsummary (passed / runs):")
    names = list(dict.fromkeys(name for name, _, _ in p.RESULTS))
    for name in names:
        runs = [ok for n, ok, _ in p.RESULTS if n == name]
        print(f"  {sum(runs)}/{len(runs)}  {name}")
    sys.exit(0 if all(ok for _, ok, _ in p.RESULTS) else 1)


if __name__ == "__main__":
    main()
