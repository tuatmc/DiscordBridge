"""手元のGTNH日本語overlay ZIPの通常.langを, DiscordBridgeの通知用上書きへまとめる."""

import argparse
from datetime import datetime
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import tempfile
import zipfile


def parse_lang(content):
    """Minecraft 1.7.10のUTF-8 key=value. ForgeのS:key形式は入力にしない."""
    values = {}
    for line in content.decode("utf-8-sig").splitlines():
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        if key:
            values[key] = value
    return values


def merge_overlay(archive, language):
    """loadを名前順に結合し, forceloadを最後に適用する. ZIPからは展開せず読む."""
    candidates = []
    for entry in archive.infolist():
        path = PurePosixPath(entry.filename)
        if path.name.lower() != language.lower() + ".lang":
            continue
        if not entry.filename.startswith(("config/txloader/load/", "config/txloader/forceload/")):
            continue
        if entry.file_size > 16 * 1024 * 1024:
            raise ValueError(f"Language file is unexpectedly large: {entry.filename}")
        candidates.append(entry)
    candidates.sort(key=lambda item: ("/forceload/" in item.filename, item.filename))
    translations = {}
    for entry in candidates:
        translations.update(parse_lang(archive.read(entry)))
    if not translations:
        raise ValueError("No txloader language files found in this overlay ZIP")
    return translations, len(candidates)


def save(path, translations, replace):
    """原本をバックアップしてから同一ディレクトリ内で置き換える."""
    if path.exists() and not replace:
        raise FileExistsError(f"Already exists; review it before using --replace: {path}")
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        stamp = datetime.now().strftime("%Y%m%d-%H%M%S-%f")
        shutil.copy2(path, path.with_name(path.name + "." + stamp + ".bak"))
    header = "# DiscordBridge notification overrides imported from a local GTNH translation overlay.\n"
    content = header + "".join(f"{key}={value}\n" for key, value in sorted(translations.items()))
    with tempfile.NamedTemporaryFile(dir=path.parent, prefix=path.name, suffix=".tmp", delete=False) as output:
        temporary = Path(output.name)
        output.write(content.encode("utf-8"))
    try:
        os.replace(temporary, path)
    finally:
        temporary.unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("overlay", type=Path)
    parser.add_argument("output", type=Path, help="例: server/config/discordbridge/lang/ja_jp.lang")
    parser.add_argument("--language", default="ja_jp")
    parser.add_argument("--replace", action="store_true", help="既存ファイルをバックアップして置き換える")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-zA-Z0-9]+_[a-zA-Z0-9]+", args.language):
        parser.error("language must be a language_region code")
    try:
        with zipfile.ZipFile(args.overlay) as archive:
            translations, count = merge_overlay(archive, args.language)
        save(args.output, translations, args.replace)
    except (OSError, ValueError, zipfile.BadZipFile) as error:
        parser.exit(1, f"Error: {error}\n")
    print(f"Imported {len(translations)} keys from {count} language files: {args.output}")
    print("The Forge-format GregTech_*.lang file is not imported. Restart or reload DiscordBridge to refresh translations.")


if __name__ == "__main__":
    main()
