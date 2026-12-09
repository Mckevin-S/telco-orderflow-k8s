"""Ligne de commande et petite API HTTP (stdlib) de l'assistant."""
from __future__ import annotations

import argparse
import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from .assistant import OllamaModel, RunbookAssistant
from .corpus import load_directory
from .search import Bm25Index

DEFAULT_RUNBOOKS = Path(__file__).resolve().parents[4] / "docs" / "runbooks"


def build(runbooks: Path, use_llm: bool) -> RunbookAssistant:
    model = OllamaModel(os.getenv("OLLAMA_URL", "http://localhost:11434"), os.getenv("OLLAMA_MODEL", "llama3.1:8b")) if use_llm else None
    return RunbookAssistant(Bm25Index(load_directory(runbooks)), model)


def make_handler(assistant: RunbookAssistant):
    class Handler(BaseHTTPRequestHandler):
        def do_POST(self) -> None:  # noqa: N802 (nom imposé par http.server)
            if self.path != "/ask":
                self.send_error(404)
                return
            length = int(self.headers.get("Content-Length", 0))
            try:
                question = json.loads(self.rfile.read(length) or b"{}").get("question", "")
                answer = assistant.ask(question)
                body, status = {"answer": answer.text, "citations": answer.citations, "grounded": answer.grounded}, 200
            except ValueError as error:
                body, status = {"error": str(error)}, 400
            payload = json.dumps(body, ensure_ascii=False).encode()
            self.send_response(status)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            self.wfile.write(payload)

        def log_message(self, *args) -> None:
            pass

    return Handler


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Assistant de runbooks OrderFlow")
    parser.add_argument("question", nargs="?", help="question posée (sinon : serveur HTTP)")
    parser.add_argument("--runbooks", type=Path, default=Path(os.getenv("RUNBOOKS_DIR", DEFAULT_RUNBOOKS)))
    parser.add_argument("--llm", action="store_true", help="générer la réponse avec Ollama")
    parser.add_argument("--port", type=int, default=8095)
    args = parser.parse_args(argv)

    assistant = build(args.runbooks, args.llm)
    if args.question:
        answer = assistant.ask(args.question)
        print(answer.text)
        for i, citation in enumerate(answer.citations, start=1):
            print(f"  [{i}] {citation}")
        return 0
    ThreadingHTTPServer(("0.0.0.0", args.port), make_handler(assistant)).serve_forever()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
