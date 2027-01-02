#!/usr/bin/env python3
"""Assemble a deterministic unsigned APK from aapt2 output, DEX and arm64 libraries."""
import pathlib
import sys
import zipfile

base, additions, destination = map(pathlib.Path, sys.argv[1:])
entries = {}
with zipfile.ZipFile(base) as archive:
    for item in archive.infolist():
        if item.is_dir():
            continue
        if item.filename in entries:
            raise ValueError("Duplicate ZIP entry: " + item.filename)
        entries[item.filename] = (archive.read(item), item.compress_type)
for path in additions.rglob("*"):
    if path.is_file():
        name = path.relative_to(additions).as_posix()
        if name in entries or not (name.startswith("classes") and name.endswith(".dex") or name.startswith("lib/arm64-v8a/") and name.endswith(".so")):
            raise ValueError("Unexpected or duplicate ZIP entry: " + name)
        entries[name] = (path.read_bytes(), zipfile.ZIP_STORED)
with zipfile.ZipFile(destination, "w", allowZip64=False, compresslevel=9) as output:
    for name, (data, method) in sorted(entries.items()):
        entry = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
        entry.create_system = 3
        entry.external_attr = 0o100644 << 16
        entry.compress_type = method
        output.writestr(entry, data, compress_type=method, compresslevel=9)
