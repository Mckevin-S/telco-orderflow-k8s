import io
import json
import os
import tempfile
import unittest
from contextlib import redirect_stdout

import forecast


class HoltTest(unittest.TestCase):
    def test_prolonge_une_tendance_lineaire(self):
        prevision = forecast.holt([100, 110, 120, 130, 140], horizon=3, alpha=0.9, beta=0.9)
        self.assertAlmostEqual(prevision[0], 150, delta=2)
        self.assertGreater(prevision[2], prevision[0])

    def test_ne_prevoit_jamais_de_valeur_negative(self):
        self.assertTrue(all(v >= 0 for v in forecast.holt([50, 30, 10, 2], horizon=5)))

    def test_exige_deux_jours_d_historique(self):
        with self.assertRaises(ValueError):
            forecast.holt([10], horizon=1)

    def test_refuse_des_parametres_hors_bornes(self):
        with self.assertRaises(ValueError):
            forecast.holt([1, 2], horizon=1, alpha=0)


class ReplicasTest(unittest.TestCase):
    def test_respecte_le_minimum_de_haute_disponibilite(self):
        _, replicas = forecast.replicas_needed(100, 0.15, 12, 40)
        self.assertEqual(replicas, 3)

    def test_ajoute_des_replicas_au_dela_de_la_capacite(self):
        peak, replicas = forecast.replicas_needed(200_000, 0.15, 12, 40)
        self.assertAlmostEqual(peak, 100.0)
        self.assertEqual(replicas, 4)  # 100 req/s × 1,3 / 40 = 3,25 → 4


class CliTest(unittest.TestCase):
    def test_produit_un_plan_json_depuis_l_export_dbt(self):
        with tempfile.NamedTemporaryFile("w", suffix=".csv", delete=False) as f:
            f.write("order_date,orders_placed\n2026-12-02,4\n2026-12-01,3\n2026-12-03,6\n")
        try:
            out = io.StringIO()
            with redirect_stdout(out):
                code = forecast.main([f.name, "--horizon", "2"])
            plan = json.loads(out.getvalue())
            self.assertEqual(code, 0)
            self.assertEqual([p["day"] for p in plan], [1, 2])
            self.assertTrue(all(p["replicas"] >= 3 for p in plan))
        finally:
            os.unlink(f.name)

    def test_signale_un_fichier_absent(self):
        self.assertEqual(forecast.main(["/inexistant.csv"]), 1)


if __name__ == "__main__":
    unittest.main()
