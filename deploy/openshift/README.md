# Déploiement sur OpenShift (OpenShift Local / CRC)

```bash
crc start
oc new-project orderflow
oc create secret generic orderflow-db --from-literal=order-password=… --from-literal=billing-connection-string='Host=…'
# Argo Rollouts : opérateur « Argo Rollouts » (OperatorHub) ou manifests officiels
helm upgrade --install orderflow ../helm/orderflow -f ../helm/orderflow/values-openshift.yaml
oc get routes
```

Spécificités prises en compte :

- **SCC restricted-v2** : aucune image ne fixe d'UID ; les fichiers appartiennent au groupe 0
  (`--chown=1001:0` dans les Dockerfiles) et `runAsUser` est vide dans `values-openshift.yaml`.
- **Système de fichiers en lecture seule** : `/tmp` monté en `emptyDir`.
- **Routes** à la place de l'Ingress, terminaison TLS en *edge*.
- **NetworkPolicies** : sélecteur `network.openshift.io/policy-group: ingress` pour le routeur.
