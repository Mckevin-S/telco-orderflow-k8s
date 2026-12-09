"""Prévision de capacité d'order-service, exécutée en job batch Slurm.

Lit l'historique quotidien des commandes (export dbt `kpi_daily_orders`), prévoit les prochains jours par lissage
exponentiel double (méthode de Holt) et en déduit le nombre de réplicas à prévoir pour absorber le pic horaire.
Bibliothèque standard uniquement : le job tourne sur n'importe quel nœud de calcul.
"""
from __future__ import annotations

import argparse
import csv
import json
import math
import sys
from dataclasses import asdict, dataclass


@dataclass(frozen=True)
class Forecast:
    day: int
    orders: float
    peak_per_second: float
    replicas: int


def holt(series: list[float], horizon: int, alpha: float = 0.5, beta: float = 0.3) -> list[float]:
    """Lissage exponentiel double : niveau + tendance. Renvoie `horizon` valeurs prévues (jamais négatives)."""
    if len(series) < 2:
        raise ValueError("Au moins deux jours d'historique sont nécessaires")
    if not (0 < alpha <= 1 and 0 < beta <= 1):
        raise ValueError("alpha et beta doivent être dans ]0, 1]")
    level, trend = series[0], series[1] - series[0]
    for value in series[1:]:
        previous = level
        level = alpha * value + (1 - alpha) * (level + trend)
        trend = beta * (level - previous) + (1 - beta) * trend
    return [max(0.0, level + (h + 1) * trend) for h in range(horizon)]


def replicas_needed(daily_orders: float, peak_hour_share: float, requests_per_order: float,
                    capacity_per_replica: float, min_replicas: int = 3, headroom: float = 0.3) -> tuple[float, int]:
    """Débit de pointe (requêtes/s) et réplicas nécessaires avec une marge de sécurité."""
    peak_rps = daily_orders * peak_hour_share * requests_per_order / 3600
    needed = math.ceil(peak_rps * (1 + headroom) / capacity_per_replica) if peak_rps > 0 else 0
    return peak_rps, max(min_replicas, needed)


def read_history(path: str) -> list[float]:
    with open(path, newline="", encoding="utf-8") as handle:
        rows = sorted(csv.DictReader(handle), key=lambda r: r["order_date"])
    return [float(r["orders_placed"]) for r in rows]


def plan(history: list[float], horizon: int, peak_hour_share: float, requests_per_order: float,
         capacity_per_replica: float) -> list[Forecast]:
    result = []
    for day, orders in enumerate(holt(history, horizon), start=1):
        peak, replicas = replicas_needed(orders, peak_hour_share, requests_per_order, capacity_per_replica)
        result.append(Forecast(day, round(orders, 1), round(peak, 3), replicas))
    return result


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("history", help="CSV avec les colonnes order_date et orders_placed")
    parser.add_argument("--horizon", type=int, default=14)
    parser.add_argument("--peak-hour-share", type=float, default=0.15, help="part des commandes à l'heure de pointe")
    parser.add_argument("--requests-per-order", type=float, default=12, help="appels API par commande (saga + suivi)")
    parser.add_argument("--capacity-per-replica", type=float, default=40, help="requêtes/s tenues par un réplica (mesure k6)")
    args = parser.parse_args(argv)
    try:
        forecasts = plan(read_history(args.history), args.horizon, args.peak_hour_share,
                         args.requests_per_order, args.capacity_per_replica)
    except (OSError, ValueError, KeyError) as error:
        print(f"Erreur : {error}", file=sys.stderr)
        return 1
    json.dump([asdict(f) for f in forecasts], sys.stdout, ensure_ascii=False, indent=2)
    print()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
