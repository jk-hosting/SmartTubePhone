"""Prints the release notes for a version, taken from its CHANGELOG.md section.

usage: release_notes.py <version>          notes for one version (exit 1 if missing)
       release_notes.py --versions         every version in the changelog, newest first
"""
import os
import re
import sys
from pathlib import Path

CHANGELOG = Path(__file__).resolve().parents[2] / "CHANGELOG.md"
REPO = os.environ.get("GITHUB_REPOSITORY", "jk-hosting/SmartTubePhone")
HEADING = re.compile(r"^## +v?(\d+\.\d+\.\d+)\s*$", re.M)


def sections():
    text = CHANGELOG.read_text(encoding="utf-8")
    marks = list(HEADING.finditer(text))
    for i, m in enumerate(marks):
        end = marks[i + 1].start() if i + 1 < len(marks) else len(text)
        yield m.group(1), text[m.end():end].strip()


def unwrap(text):
    """Joins hard-wrapped lines: GitHub shows every newline of a release body as a line break."""
    out = []
    for line in text.splitlines():
        stripped = line.strip()
        starts_block = (not stripped or stripped.startswith(("#", "- ", "* ", "---", "|", ">"))
                        or re.match(r"\d+\. ", stripped))
        if starts_block or not out or not out[-1].strip() or out[-1].lstrip().startswith("#"):
            out.append(line.rstrip())
        else:
            out[-1] = out[-1].rstrip() + " " + stripped
    return "\n".join(out)


def notes(version):
    for v, body in sections():
        if v == version:
            body = unwrap(body)
            footer = (
                "\n\n---\n"
                f"**Install:** download `SmartTubePhone-{version}-arm64.apk` below and open it on the phone. "
                "It installs over earlier versions and keeps your settings (Android 8.0+, arm64).\n\n"
                f"[Full changelog](https://github.com/{REPO}/blob/main/CHANGELOG.md)"
            )
            return body + footer
    return None


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    if sys.argv[1] == "--versions":
        print("\n".join(v for v, _ in sections()))
        sys.exit(0)
    result = notes(sys.argv[1])
    if result is None:
        sys.exit(1)
    print(result)
