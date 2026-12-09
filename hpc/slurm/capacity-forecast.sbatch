#!/bin/bash
#SBATCH --job-name=orderflow-capacity
#SBATCH --partition=batch
#SBATCH --ntasks=1
#SBATCH --cpus-per-task=1
#SBATCH --mem=256M
#SBATCH --time=00:05:00
#SBATCH --output=/shared/results/capacity-%j.json
#SBATCH --error=/shared/results/capacity-%j.err

# Prévision de capacité à 14 jours à partir de l'export KPI du jour.
set -euo pipefail
srun python3 /shared/capacity-forecast/forecast.py /shared/exports/kpi_daily_orders.csv --horizon 14
