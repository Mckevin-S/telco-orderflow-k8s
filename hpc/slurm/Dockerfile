# Mini-cluster Slurm mono-nœud (slurmctld + slurmd) pour exécuter les jobs batch en local.
FROM ubuntu:24.04
RUN apt-get update \
 && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends slurm-wlm munge python3 \
 && rm -rf /var/lib/apt/lists/*
COPY slurm.conf /etc/slurm/slurm.conf
COPY entrypoint.sh /usr/local/bin/entrypoint.sh
RUN chmod +x /usr/local/bin/entrypoint.sh && mkdir -p /shared/results /var/spool/slurmd /var/spool/slurmctld
ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]
