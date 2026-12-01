"""Turn the pinned 1.21.11 intermediary names into Loom's source namespace."""

import re
import sys
from pathlib import Path
from zipfile import ZipFile

original, output = map(Path, sys.argv[1:])
with ZipFile(original) as archive:
    rows = archive.read("mappings/mappings.tiny").decode().splitlines()
assert rows[0] == "tiny\t2\t0\tofficial\tintermediary", rows[0]
classes = {}
for row in rows[1:]:
    fields = row.split("\t")
    if fields[0] == "c":
        _, old, new = fields
        classes[old] = new

transformed = ["tiny\t2\t0\tintermediary\tnamed"]
for row in rows[1:]:
    fields = row.split("\t")
    if fields[0] == "c":
        transformed.append(f"c\t{fields[2]}\t{fields[2]}")
    elif len(fields) >= 5 and fields[0] == "" and fields[1] in ("f", "m"):
        kind, descriptor, name = fields[1], fields[2], fields[4]
        descriptor = re.sub(r"L([^;]+);", lambda m: "L" + classes.get(m[1], m[1]) + ";", descriptor)
        transformed.append(f"\t{kind}\t{descriptor}\t{name}\t{name}")

with ZipFile(output, "w") as archive:
    archive.writestr("mappings/mappings.tiny", "\n".join(transformed) + "\n")
