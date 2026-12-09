# runbook-assistant

Assistant d'exploitation : répond aux questions de l'astreinte à partir de `docs/runbooks/`, **en citant ses
sources**, et refuse de répondre quand aucun runbook n'est pertinent.

- Recherche BM25 maison (accents, mots vides, pluriels), sans dépendance.
- Génération optionnelle par un LLM local (Ollama) : les extraits sont délimités et présentés comme des données,
  la réponse doit citer `[n]` ; une citation inventée ou absente marque la réponse comme non fiable.
- Sans LLM : réponse extractive (la section la plus pertinente, citée).

```bash
poetry install && poetry run pytest
poetry run runbook-assistant "commande bloquée en facturation"
poetry run runbook-assistant --llm "le canary est refusé"   # nécessite Ollama
poetry run runbook-assistant                                # API : POST /ask {"question": "…"} sur le port 8095
```
