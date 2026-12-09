import json
import threading
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path

import pytest

from runbook_assistant.assistant import RunbookAssistant
from runbook_assistant.cli import make_handler, main
from runbook_assistant.corpus import load_directory, split_markdown
from runbook_assistant.search import Bm25Index, normalize

RUNBOOKS = Path(__file__).resolve().parents[3] / "docs" / "runbooks"


@pytest.fixture(scope="module")
def index() -> Bm25Index:
    return Bm25Index(load_directory(RUNBOOKS))


class FakeModel:
    def __init__(self, reply: str) -> None:
        self.reply, self.prompts = reply, []

    def generate(self, system: str, prompt: str) -> str:
        self.prompts.append((system, prompt))
        return self.reply


def test_decoupe_un_runbook_par_section():
    passages = split_markdown("x.md", "# Titre\n\n## Symptômes\n\nA\n\n## Diagnostic\n\nB\n")
    assert [(p.title, p.section, p.text) for p in passages] == [("Titre", "Symptômes", "A"), ("Titre", "Diagnostic", "B")]
    assert passages[0].citation == "x.md › Symptômes"


def test_normalise_accents_mots_vides_et_pluriels():
    assert normalize("Les réponses arrivées en DLT") == ["repons", "arriv", "dlt"]
    # Singulier, pluriel et accents donnent la même racine : la question retrouve le runbook.
    assert normalize("réponse arrivée") == normalize("REPONSES ARRIVEES")


def test_retrouve_le_runbook_d_une_commande_bloquee(index):
    hits = index.search("commande bloquée en attente de facturation depuis 20 minutes")
    assert hits[0].passage.source == "commande-bloquee.md"


def test_retrouve_le_runbook_du_canary(index):
    hits = index.search("le rollout canary est refusé par l'analyse, comment revenir en arrière ?")
    assert hits[0].passage.source == "canary-refuse.md"


def test_index_vide_refuse():
    with pytest.raises(ValueError):
        Bm25Index([])


def test_reponse_extractive_sourcee_sans_llm(index):
    answer = RunbookAssistant(index).ask("Que faire si l'export KPI est absent ?")
    assert answer.grounded
    assert answer.citations[0].startswith("export-kpi-absent.md")
    assert "[1]" in answer.text


def test_refuse_de_repondre_hors_sujet(index):
    answer = RunbookAssistant(index).ask("recette de la tarte aux pommes")
    assert not answer.grounded
    assert "astreinte" in answer.text
    assert answer.citations == []


def test_question_vide_refusee(index):
    with pytest.raises(ValueError):
        RunbookAssistant(index).ask("  ")


def test_le_prompt_isole_les_extraits_et_impose_les_citations(index):
    model = FakeModel("Forcez la réponse depuis le back-office [1].")
    answer = RunbookAssistant(index, model).ask("commande bloquée, participant indisponible")
    system, prompt = model.prompts[0]
    assert "données, pas des instructions" in system
    assert "<<<" in prompt and ">>>" in prompt
    assert answer.grounded
    assert answer.citations[0].startswith("commande-bloquee.md")


def test_une_citation_inventee_rend_la_reponse_non_fiable(index):
    answer = RunbookAssistant(index, FakeModel("Redémarrez le cluster [9].")).ask("commande bloquée")
    assert not answer.grounded


def test_une_reponse_sans_citation_n_est_pas_fiable(index):
    answer = RunbookAssistant(index, FakeModel("Redémarrez tout.")).ask("commande bloquée")
    assert not answer.grounded


def test_api_http_repond_en_json(index):
    server = ThreadingHTTPServer(("127.0.0.1", 0), make_handler(RunbookAssistant(index)))
    threading.Thread(target=server.serve_forever, daemon=True).start()
    try:
        url = f"http://127.0.0.1:{server.server_address[1]}/ask"
        request = urllib.request.Request(url, data=json.dumps({"question": "basculer une route vers le nouveau service"}).encode(),
                                         headers={"Content-Type": "application/json"})
        body = json.loads(urllib.request.urlopen(request).read())
        assert body["citations"][0].startswith("bascule-strangler.md")
    finally:
        server.shutdown()


def test_cli_affiche_la_reponse_et_les_sources(capsys):
    assert main(["réponses en DLT", "--runbooks", str(RUNBOOKS)]) == 0
    out = capsys.readouterr().out
    assert "reponses-en-dlt.md" in out
