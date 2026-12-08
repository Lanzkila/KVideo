#!/usr/bin/env python3
"""Generate a date-grouped changelog from Git history without third-party packages."""
from __future__ import annotations

import os
import re
import subprocess
from collections import defaultdict
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CHANGELOG = ROOT / "CHANGELOG.md"
START = "<!-- KVIDEO-AUTO-CHANGELOG:START -->"
END = "<!-- KVIDEO-AUTO-CHANGELOG:END -->"
BOT_PREFIXES = ("chore(changelog):", "docs(changelog):")
CATEGORIES = {
    "feat": "Features", "fix": "Fixes", "perf": "Performance",
    "refactor": "Refactoring", "test": "Tests", "docs": "Documentation",
    "build": "Build", "ci": "CI", "chore": "Maintenance",
}


def git(*args: str) -> str:
    env = os.environ.copy()
    env["TZ"] = "Asia/Kuala_Lumpur"
    return subprocess.check_output(["git", *args], cwd=ROOT, text=True, env=env).strip()


def classify(subject: str) -> tuple[str, str]:
    match = re.match(r"^(feat|fix|perf|refactor|test|docs|build|ci|chore)(?:\([^)]*\))?!?:\s*(.+)$", subject, re.I)
    if match:
        key = match.group(1).lower()
        return CATEGORIES[key], match.group(2).strip()
    return "Other", subject.strip()


def collect_entries() -> dict[str, dict[str, list[tuple[str, str]]]]:
    raw = git("log", "--no-merges", "--date=short", "--pretty=format:%h%x1f%ad%x1f%s")
    grouped: dict[str, dict[str, list[tuple[str, str]]]] = defaultdict(lambda: defaultdict(list))
    for line in raw.splitlines():
        if not line:
            continue
        short_sha, day, subject = line.split("\x1f", 2)
        if subject.startswith(BOT_PREFIXES):
            continue
        try:
            date.fromisoformat(day)
        except ValueError:
            continue
        category, summary = classify(subject)
        grouped[day][category].append((short_sha, summary))
    return grouped


def render(entries: dict[str, dict[str, list[tuple[str, str]]]]) -> str:
    if not entries:
        return "_No tracked commits yet._"
    sections: list[str] = []
    for day in sorted(entries, reverse=True):
        sections.append(f"### {day}")
        categories = entries[day]
        for category in sorted(categories, key=lambda name: (name == "Other", name)):
            sections.append(f"\n**{category}**")
            for sha, summary in categories[category]:
                safe = summary.replace("\r", " ").replace("\n", " ").replace("[", "\\[").replace("]", "\\]")
                sections.append(f"- {safe} ([{sha}](https://github.com/Lanzkila/KVideo/commit/{sha}))")
        sections.append("")
    return "\n".join(sections).strip()


def update_changelog() -> bool:
    if not CHANGELOG.exists():
        raise FileNotFoundError("CHANGELOG.md must exist with auto-changelog markers")
    original = CHANGELOG.read_text(encoding="utf-8")
    if original.count(START) != 1 or original.count(END) != 1:
        raise ValueError("CHANGELOG markers must each appear exactly once")
    start = original.index(START) + len(START)
    end = original.index(END)
    if end < start:
        raise ValueError("CHANGELOG markers are out of order")
    updated = original[:start] + "\n\n" + render(collect_entries()) + "\n\n" + original[end:]
    if updated == original:
        return False
    CHANGELOG.write_text(updated, encoding="utf-8")
    return True


if __name__ == "__main__":
    print("CHANGELOG.md updated" if update_changelog() else "CHANGELOG.md already current")
