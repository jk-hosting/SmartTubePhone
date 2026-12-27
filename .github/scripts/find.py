"""Prints the centre "x y" of the first UI node whose text or content-desc matches.

usage: find.py <uiautomator.xml> <text> [<text>...]   (exact match first, then substring)
"""
import re
import sys
import xml.etree.ElementTree as ET

path, wanted = sys.argv[1], sys.argv[2:]
try:
    nodes = list(ET.parse(path).iter("node"))
except Exception:
    sys.exit(1)


def centre(node):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


for exact in (True, False):
    for w in wanted:
        for n in nodes:
            for attr in ("text", "content-desc"):
                v = n.get(attr) or ""
                if (v == w) if exact else (w.lower() in v.lower() and v):
                    c = centre(n)
                    if c:
                        print(c[0], c[1])
                        sys.exit(0)
sys.exit(1)
