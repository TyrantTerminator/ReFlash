"""Translate literal intermediary selectors using the two official 1.21.11 maps."""

from collections import defaultdict
import re
from zipfile import ZipFile

TYPES = dict(zip(("void", "boolean", "byte", "char", "short", "int", "long", "float", "double"), "VZBCSIJFD"))

def download_mojang_map(output):
    import hashlib
    import json
    from urllib.request import urlopen
    def get(url):
        with urlopen(url, timeout=40) as response:
            return response.read()
    manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
    release = next(item for item in manifest["versions"] if item["id"] == "1.21.11")
    matches = json.loads(get(release["url"]))["downloads"]["client_mappings"]
    data = get(matches["url"])
    if hashlib.sha1(data).hexdigest() != matches["sha1"]:
        raise ValueError("Mojang client mapping checksum mismatch")
    output.write_bytes(data)

def load_names(intermediary, mojang):
    lines = mojang.read_text().splitlines()
    official = {}
    for row in lines:
        if re.match(r"^\S+ -> \S+:$", row):
            name, obfuscated = row[:-1].split(" -> ")
            official[name] = obfuscated.replace(".", "/")
    def descriptor(name):
        if name.endswith("[]"):
            return "[" + descriptor(name[:-2])
        if name in TYPES:
            return TYPES[name]
        return "L" + official.get(name, name.replace(".", "/")) + ";"
    members = {}
    owner = None
    for row in lines:
        if re.match(r"^\S+ -> \S+:$", row):
            owner = row[:-1].split(" -> ")[1].replace(".", "/")
        elif row.startswith("    ") and " -> " in row and owner:
            left, obfuscated = row.strip().split(" -> ")
            left = re.sub(r"^\d+:\d+:", "", left)
            function = re.match(r"(\S+) ([\w$<>]+)\(([^)]*)\)", left)
            if function:
                result, name, arguments = function.groups()
                signature = "(" + "".join(descriptor(a) for a in arguments.split(",") if a) + ")" + descriptor(result)
                members[owner, "m", signature, obfuscated] = name
            else:
                parts = left.split()
                if len(parts) == 2:
                    field_type, name = parts
                    members[owner, "f", descriptor(field_type), obfuscated] = name
    with ZipFile(intermediary) as archive:
        rows = archive.read("mappings/mappings.tiny").decode().splitlines()
    obfuscated_classes = {v:k.replace(".", "/") for k,v in official.items()}
    replacements = {}
    member_names = defaultdict(set)
    for row in rows[1:]:
        fields = row.split("\t")
        if fields[0] == "c":
            owner = fields[1]
            named = obfuscated_classes.get(owner)
            if named:
                replacements[fields[2]] = named
                replacements[fields[2].replace("/", ".")] = named.replace("/", ".")
        elif len(fields) >= 5 and fields[0] == "" and fields[1] in ("f", "m"):
            mapped = members.get((owner, fields[1], fields[2], fields[3]))
            if mapped:
                member_names[fields[4]].add(mapped)
    replacements.update({key: next(iter(values)) for key, values in member_names.items() if len(values) == 1})
    return replacements

def translate_literals(source, names):
    selector = re.compile(r"net[./]minecraft[./]class_\d+(?:\$class_\d+)*|(?<!\w)(?:field|method)_\d+(?!\w)")
    literal = re.compile(r'"(?:\\.|[^"\\])*"')
    return literal.sub(lambda m: selector.sub(lambda s: names.get(s[0], s[0]), m[0]), source)

if __name__ == "__main__":
    import sys
    from pathlib import Path
    download_mojang_map(Path(sys.argv[1]))
