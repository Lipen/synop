#!/usr/bin/env python3
"""Raise VERSION, move Unreleased changelog entries under the new version and commit."""

import datetime
import pathlib
import re
import subprocess
import sys


def main() -> None:
    args = sys.argv[1:]
    if len(args) > 1:
        sys.exit(f"bump: expected one argument (patch, minor or major), got {len(args)}")
    part = args[0] if args else "minor"
    if part not in {"patch", "minor", "major"}:
        sys.exit(f"bump: expected patch, minor or major, got '{part}'")

    root = pathlib.Path(__file__).resolve().parent.parent
    status = subprocess.run(
        ["git", "status", "--porcelain"],
        cwd=root,
        capture_output=True,
        text=True,
        check=True,
    )
    if status.stdout.strip():
        sys.exit("bump: working tree is dirty")

    version_file = root / "VERSION"
    current = version_file.read_text(encoding="utf-8").strip()
    if not re.fullmatch(r"\d+\.\d+\.\d+", current):
        sys.exit(f"bump: VERSION must be X.Y.Z, got '{current}'")

    major, minor, patch = (int(x) for x in current.split("."))
    if part == "patch":
        patch += 1
    elif part == "minor":
        minor, patch = minor + 1, 0
    else:
        major, minor, patch = major + 1, 0, 0
    if major > 0:
        sys.exit(f"bump: {major}.0.0 leaves 0.x; 1.0 stays blocked until explicitly planned")
    next_version = f"{major}.{minor}.{patch}"

    changelog = root / "CHANGELOG.md"
    text = changelog.read_text(encoding="utf-8")
    match = re.search(r"^## \[Unreleased\][^\n]*\n(.*?)(?=^## \[|\Z)", text, re.M | re.S)
    if match is None:
        sys.exit("bump: CHANGELOG.md has no ## [Unreleased] section")
    body = match.group(1)
    if "- " in body:
        date = datetime.date.today().isoformat()
        replacement = f"## [Unreleased]\n\n## [{next_version}] - {date}\n{body}"
        changelog.write_text(text[: match.start()] + replacement + text[match.end() :], encoding="utf-8")

    version_file.write_text(next_version + "\n", encoding="utf-8")

    subprocess.run(["git", "add", "VERSION", "CHANGELOG.md"], cwd=root, check=True)
    subprocess.run(["git", "commit", "-S", "-m", f"chore: release v{next_version}"], cwd=root, check=True)
    print(f"bumped to {next_version}")
    print("next: push master, then trigger the Release workflow (just release)")


if __name__ == "__main__":
    main()
