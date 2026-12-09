"""Recherche lexicale BM25, sans dépendance, adaptée au français (accents, mots vides)."""
from __future__ import annotations

import math
import re
import unicodedata
from collections import Counter
from dataclasses import dataclass

from .corpus import Passage

_STOPWORDS = {
    "le", "la", "les", "un", "une", "des", "de", "du", "d", "l", "et", "ou", "a", "au", "aux", "en", "dans",
    "par", "pour", "sur", "que", "qui", "quoi", "est", "sont", "ce", "cette", "ces", "se", "ne", "pas",
    "il", "elle", "on", "je", "nous", "vous", "faire", "fait", "comment", "quand", "y", "avec", "son", "sa",
}


def normalize(text: str) -> list[str]:
    folded = unicodedata.normalize("NFKD", text.lower())
    folded = "".join(c for c in folded if not unicodedata.combining(c))
    tokens = re.findall(r"[a-z0-9_]+", folded)
    return [_stem(t) for t in tokens if t not in _STOPWORDS and len(t) > 1]


def _stem(token: str) -> str:
    """Racinisation minimale : singulier et pluriel, masculin et féminin donnent la même racine."""
    for suffix in ("ements", "ement", "ations", "ation"):
        if token.endswith(suffix) and len(token) - len(suffix) >= 4:
            return token[: -len(suffix)]
    for ending in ("s", "e", "e"):  # « arrivées » → « arrivee » → « arrive » → « arriv »
        if token.endswith(ending) and len(token) > 4:
            token = token[:-1]
    return token


@dataclass(frozen=True)
class Hit:
    passage: Passage
    score: float


class Bm25Index:
    def __init__(self, passages: list[Passage], k1: float = 1.5, b: float = 0.75) -> None:
        if not passages:
            raise ValueError("Aucun runbook à indexer")
        self.passages = passages
        self.k1, self.b = k1, b
        self.docs = [Counter(normalize(f"{p.title} {p.section} {p.text}")) for p in passages]
        self.lengths = [sum(d.values()) for d in self.docs]
        self.avg_length = sum(self.lengths) / len(self.lengths)
        df = Counter(term for d in self.docs for term in d)
        n = len(self.docs)
        self.idf = {t: math.log(1 + (n - f + 0.5) / (f + 0.5)) for t, f in df.items()}

    def search(self, query: str, top_k: int = 3) -> list[Hit]:
        terms = normalize(query)
        hits = []
        for passage, doc, length in zip(self.passages, self.docs, self.lengths):
            score = 0.0
            for t in terms:
                tf = doc.get(t, 0)
                if tf:
                    score += self.idf[t] * tf * (self.k1 + 1) / (tf + self.k1 * (1 - self.b + self.b * length / self.avg_length))
            if score > 0:
                hits.append(Hit(passage, score))
        return sorted(hits, key=lambda h: h.score, reverse=True)[:top_k]
