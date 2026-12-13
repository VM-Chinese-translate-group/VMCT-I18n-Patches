"""List likely player-visible string constants changed between two MTS JARs."""

import argparse
import re
from pathlib import Path
from zipfile import ZipFile


def string_constants(bytecode):
    count = int.from_bytes(bytecode[8:10], "big")
    strings = {}
    references = []
    offset = 10
    index = 1
    while index < count:
        tag = bytecode[offset]
        offset += 1
        if tag == 1:
            size = int.from_bytes(bytecode[offset:offset + 2], "big")
            offset += 2
            raw = bytecode[offset:offset + size]
            strings[index] = raw.replace(b"\xc0\x80", b"\x00").decode("utf-8", errors="replace")
        else:
            size = {3: 4, 4: 4, 5: 8, 6: 8, 7: 2, 8: 2, 9: 4, 10: 4, 11: 4,
                    12: 4, 15: 3, 16: 2, 17: 4, 18: 4, 19: 2, 20: 2}[tag]
            if tag == 8:
                references.append(int.from_bytes(bytecode[offset:offset + size], "big"))
            if tag in {5, 6}:
                index += 1
        offset += size
        index += 1
    return {strings[reference].replace("\x01", "%s") for reference in references}


def candidates(path):
    with ZipFile(path) as jar:
        result = {}
        for name in jar.namelist():
            if not name.startswith(("minecrafttransportsimulator/", "mcinterface1201/")) or not name.endswith(".class"):
                continue
            path = name.removesuffix(".class").replace("/", ".")
            result[path] = {
                value for value in string_constants(jar.read(name))
                if re.search(r"[A-Za-z]{2,}[ :][A-Za-z]{2,}", value) or re.fullmatch(r"[A-Z]{2,}", value)
            }
        return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("previous", type=Path)
    parser.add_argument("current", type=Path)
    args = parser.parse_args()
    previous, current = candidates(args.previous), candidates(args.current)
    for name in sorted(previous.keys() | current.keys()):
        old, new = previous.get(name, set()), current.get(name, set())
        if old != new:
            print(name)
            for value in sorted(old - new):
                print(f"  - {value!r}")
            for value in sorted(new - old):
                print(f"  + {value!r}")
