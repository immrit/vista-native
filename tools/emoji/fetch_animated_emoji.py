"""Fetch Telegram Animated Emoji (.tgs, gzipped Lottie) into the chat module assets.

Usage: python tools/emoji/fetch_animated_emoji.py [--animated-only]
Downloads Telegram's animated emoji set (animated + country flags + status +
missing topic icons + dice/darts/bowling roll outcomes) from saeedtahmtan/telemoji,
validates each .tgs gzip-Lottie payload, removes stale files, and writes index.json
consumed by AnimatedEmojiCatalog.
"""
import argparse
import gzip
import json
import os
import sys
import time
import urllib.request
from concurrent.futures import ThreadPoolExecutor

sys.stdout.reconfigure(encoding="utf-8")

REPO_RAW = "https://raw.githubusercontent.com/saeedtahmtan/telemoji/main"
EMOJIS_META_URL = f"{REPO_RAW}/emojis.json"
OUT = os.path.join("feature", "chat", "src", "main", "assets", "emoji", "animated")
HEADERS = {"User-Agent": "Mozilla/5.0"}

# Telegram dice emojis that ship genuine standalone outcome animations (_2.._7).
# (Slot machine 1f3b0 uses multi-layer partial reels; 1f3b1/1f3d3/1fa80/1f3cf are
# duplicate dice placeholders in Telegram's InputStickerSetDice; 1f3c0/26bd already
# exist in the core animated pack.)
DICE_OUTCOME_CODES = {
    "U+1F3B2": "1f3b2",  # 🎲 dice (1..6)
    "U+1F3AF": "1f3af",  # 🎯 darts (miss..bullseye)
    "U+1F3B3": "1f3b3",  # 🎳 bowling (miss..strike)
}


def get(url: str, retries: int = 5) -> bytes:
    last_err: Exception | None = None
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers=HEADERS)
            return urllib.request.urlopen(req, timeout=30).read()
        except Exception as exc:  # noqa: BLE001
            last_err = exc
            if attempt + 1 < retries:
                time.sleep(1.0 * (attempt + 1))
    assert last_err is not None
    raise last_err


def is_valid_tgs_bytes(raw: bytes) -> bool:
    if not raw.startswith(b"\x1f\x8b"):
        return False
    parsed = json.loads(gzip.decompress(raw))
    return "layers" in parsed


def key_from_emoji_str(emoji: str) -> str:
    cps = [ord(ch) for ch in emoji if ord(ch) != 0xFE0F]
    return "_".join(f"{cp:x}" for cp in cps)


def key_from_entry(entry: dict) -> str | None:
    emoji_code = entry.get("emoji_code")
    if emoji_code:
        cps = [int(part.replace("U+", ""), 16) for part in emoji_code.split("_") if part]
        cps = [cp for cp in cps if cp != 0xFE0F]
        if cps:
            return "_".join(f"{cp:x}" for cp in cps)
    emoji = entry.get("emoji")
    if emoji:
        key = key_from_emoji_str(emoji)
        if key:
            return key
    return None


def select_entries(entries: list[dict], include_flags: bool) -> dict[str, str]:
    """Return mapping of normalized asset key -> telemoji relative .tgs path."""
    selected: dict[str, tuple[int, int, str]] = {}
    type_priority = {"animated": 0, "flags": 1, "status": 2, "topic_icons": 3}

    for entry in entries:
        etype = entry.get("type")
        if etype not in type_priority:
            continue
        if etype == "flags" and not include_flags:
            continue
        file_tgs = entry.get("file_tgs")
        if not file_tgs:
            continue
        key = key_from_entry(entry)
        if not key:
            continue

        variant = entry.get("variant")
        variant_rank = variant if isinstance(variant, int) else 999
        rank = (type_priority[etype], variant_rank)

        existing = selected.get(key)
        if existing is None or rank < existing[:2]:
            selected[key] = (rank[0], rank[1], file_tgs)

    mapping = {k: v[2] for k, v in selected.items()}

    # Add dice / darts / bowling outcome animations (_2.._7 -> _1.._6) and default winning outcome (_7).
    for code, base_key in DICE_OUTCOME_CODES.items():
        mapping[base_key] = f"tgs/dice/{code}_7.tgs"
        for outcome_idx in range(1, 7):
            mapping[f"{base_key}_{outcome_idx}"] = f"tgs/dice/{code}_{outcome_idx + 1}.tgs"

    return mapping


def main() -> None:
    parser = argparse.ArgumentParser(description="Fetch Telegram animated emojis (.tgs)")
    parser.add_argument(
        "--animated-only",
        action="store_true",
        help="Skip country flags and download only core animated emojis",
    )
    parser.add_argument(
        "--clean",
        action="store_true",
        help="Re-download all .tgs files from scratch",
    )
    args = parser.parse_args()

    entries = json.loads(get(EMOJIS_META_URL))
    mapping = select_entries(entries, include_flags=not args.animated_only)
    os.makedirs(OUT, exist_ok=True)

    expected_tgs = {f"{key}.tgs" for key in mapping}
    for fname in os.listdir(OUT):
        if fname.endswith(".json"):
            os.remove(os.path.join(OUT, fname))
        elif fname.endswith(".tgs") and (args.clean or fname not in expected_tgs):
            os.remove(os.path.join(OUT, fname))

    items = sorted(mapping.items())

    def work(item: tuple[str, str]) -> str | None:
        key, rel_path = item
        dest = os.path.join(OUT, f"{key}.tgs")
        if not args.clean and os.path.exists(dest):
            try:
                with open(dest, "rb") as fh:
                    if is_valid_tgs_bytes(fh.read()):
                        return key
            except Exception:  # noqa: BLE001
                pass

        url = f"{REPO_RAW}/{rel_path}"
        try:
            raw = get(url)
            if not is_valid_tgs_bytes(raw):
                raise ValueError("invalid .tgs gzip/Lottie payload")
        except Exception as exc:  # noqa: BLE001
            print("FAIL", key, rel_path, exc)
            return None

        with open(dest, "wb") as fh:
            fh.write(raw)
        return key

    with ThreadPoolExecutor(6) as pool:
        done = [k for k in pool.map(work, items) if k]

    with open(os.path.join(OUT, "index.json"), "w", encoding="utf-8") as fh:
        json.dump(sorted(done), fh, separators=(",", ":"))

    total = sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT))
    print("telegram emoji:", len(done), "/", len(items), "total bytes:", total)


if __name__ == "__main__":
    main()
