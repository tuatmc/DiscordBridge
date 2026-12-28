"""Stands in for the file hosts of Mojang, with the files that the installation of the client left."""

import functools
import hashlib
import json
from pathlib import Path
from urllib.parse import urlsplit

META_HOST, ASSETS_HOST = "piston-meta.mojang.com", "resources.download.minecraft.net"
# The descriptions of 1.7.10 to 1.8.9 name this host for the index
OLD_META_HOST = "launchermeta.mojang.com"
MANIFEST = "/mc/game/version_manifest_v2.json"


class Mojang:
    """The files of one Minecraft."""

    def __init__(self, directory: Path, minecraft):
        self._assets = directory / "assets"
        self._description = (directory / "versions" / minecraft / f"{minecraft}.json").read_bytes()
        description = json.loads(self._description)
        index = description["assetIndex"]
        self._index = (self._assets / "indexes" / f"{index['id']}.json").read_bytes()
        self._description_path = f"/v1/packages/{_sha1(self._description)}/{minecraft}.json"
        self._meta = {
            MANIFEST: json.dumps({"versions": [self._entry(minecraft)]}).encode(),
            self._description_path: self._description,
            urlsplit(index["url"]).path: self._index,
        }

    def _entry(self, minecraft):
        return {"id": minecraft, "type": "release", "url": f"https://{META_HOST}{self._description_path}",
                "sha1": _sha1(self._description)}

    def answer(self, host, path):
        """Return the content of a file, or None."""
        if host in (META_HOST, OLD_META_HOST):
            return self._meta.get(path)
        return self._object(path.rpartition("/")[2]) if path in self._object_paths else None

    @functools.cached_property
    def _objects(self):
        return {name: entry["hash"] for name, entry in json.loads(self._index)["objects"].items()}

    @functools.cached_property
    def _object_paths(self):
        return {f"/{sha1[:2]}/{sha1}" for sha1 in self._objects.values()}

    def _object(self, sha1):
        return (self._assets / "objects" / sha1[:2] / sha1).read_bytes()

    def translations(self, language):
        """Return the texts of a language such as ja_jp. Up to Minecraft 1.12.2 they are not JSON."""
        name = next(name for name in self._objects if name.lower().startswith(f"minecraft/lang/{language}."))
        text = self._object(self._objects[name]).decode()
        if name.endswith(".json"):
            return json.loads(text)
        return dict(line.split("=", 1) for line in text.splitlines() if "=" in line and not line.startswith("#"))


def _sha1(content):
    return hashlib.sha1(content).hexdigest()
