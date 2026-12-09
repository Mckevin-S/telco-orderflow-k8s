"""Découpe les runbooks Markdown en passages (une section = un passage citable)."""
from __future__ import annotations

import re
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Passage:
    id: str
    source: str
    title: str
    section: str
    text: str

    @property
    def citation(self) -> str:
        return f"{self.source} › {self.section}"


_HEADING = re.compile(r"^(#{1,3})\s+(.*)$")


def split_markdown(source: str, markdown: str) -> list[Passage]:
    title = source
    passages: list[Passage] = []
    section, lines = None, []

    def flush() -> None:
        body = "\n".join(lines).strip()
        if section and body:
            passages.append(Passage(f"{source}#{len(passages) + 1}", source, title, section, body))

    for line in markdown.splitlines():
        match = _HEADING.match(line)
        if match and len(match.group(1)) == 1:
            title = match.group(2).strip()
            continue
        if match:
            flush()
            section, lines = match.group(2).strip(), []
        else:
            lines.append(line)
    flush()
    return passages


def load_directory(directory: Path) -> list[Passage]:
    passages: list[Passage] = []
    for path in sorted(directory.glob("*.md")):
        passages.extend(split_markdown(path.name, path.read_text(encoding="utf-8")))
    return passages
