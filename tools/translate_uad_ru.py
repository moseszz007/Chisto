"""Regenerates the bundled Russian app descriptions.

The English texts come from the UAD list used by the app:

    https://raw.githubusercontent.com/Universal-Debloater-Alliance/
    universal-android-debloater-next-generation/main/resources/assets/uad_lists.json

Usage (Python 3.10+):

    py -3.10 tools/translate_uad_ru.py uad_lists.json \
        composeApp/src/commonMain/composeResources/files/uad_lists_ru.json

The script uses the public Google Translate endpoint, so it needs network
access. It is meant to be run by maintainers when the UAD list changes; the
generated file is committed and shipped in the APK.
"""

import json
import sys
import time
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor

SEP = " \u00a7\u00a7\u00a7 "
URL = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ru&dt=t&q="
BATCH_CHARS = 900
WORKERS = 6


def translate(text: str) -> str:
    for attempt in range(4):
        try:
            request = urllib.request.Request(
                URL + urllib.parse.quote(text),
                headers={"User-Agent": "Mozilla/5.0"},
            )
            raw = urllib.request.urlopen(request, timeout=45).read().decode("utf-8")
            data = json.loads(raw)
            return "".join(part[0] for part in data[0] if part and part[0])
        except Exception:  # noqa: BLE001
            if attempt == 3:
                raise
            time.sleep(1.5 * (attempt + 1))
    return ""


def make_batches(items):
    batch, size = [], 0
    for package, description in items:
        if batch and size + len(description) > BATCH_CHARS:
            yield batch
            batch, size = [], 0
        batch.append((package, description))
        size += len(description) + len(SEP)
    if batch:
        yield batch


def translate_batch(batch):
    joined = SEP.join(description for _, description in batch)
    parts = [part.strip() for part in translate(joined).split(SEP.strip())]
    if len(parts) == len(batch):
        return [(package, part) for (package, _), part in zip(batch, parts) if part]
    # A separator got lost: translate one by one so texts cannot mix up.
    result = []
    for package, description in batch:
        try:
            result.append((package, translate(description).strip()))
        except Exception:  # noqa: BLE001
            pass
    return result


def main(source_path: str, target_path: str) -> int:
    source = json.load(open(source_path, encoding="utf-8"))
    items = [
        (package, entry["description"])
        for package, entry in source.items()
        if isinstance(entry, dict)
        and isinstance(entry.get("description"), str)
        and entry["description"].strip()
    ]
    print(f"{len(items)} descriptions", flush=True)

    result = {}
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        for pairs in pool.map(translate_batch, make_batches(items)):
            for package, text in pairs:
                if text:
                    result[package] = text

    with open(target_path, "w", encoding="utf-8") as f:
        json.dump(result, f, ensure_ascii=False, sort_keys=True, separators=(",", ":"))
    print(f"saved {len(result)} entries to {target_path}", flush=True)
    return 0


if __name__ == "__main__":
    if len(sys.argv) != 3:
        print(__doc__, file=sys.stderr)
        sys.exit(2)
    sys.exit(main(sys.argv[1], sys.argv[2]))
