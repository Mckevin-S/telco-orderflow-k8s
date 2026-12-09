#!/bin/bash
# Démarre munge, le contrôleur et le démon de calcul sur le même conteneur, puis attend.
set -euo pipefail
if [ ! -f /etc/munge/munge.key ]; then
  mungekey --create --keyfile /etc/munge/munge.key
  chown munge:munge /etc/munge/munge.key && chmod 400 /etc/munge/munge.key
fi
service munge start
slurmctld
slurmd
echo "Cluster Slurm prêt : sbatch /shared/slurm/capacity-forecast.sbatch"
exec tail -f /dev/null
