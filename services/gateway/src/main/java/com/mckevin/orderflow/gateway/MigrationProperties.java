package com.mckevin.orderflow.gateway;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.util.List;

/**
 * Plan de migration strangler fig : chaque fonctionnalité est servie soit par le legacy,
 * soit par le nouveau service. Basculer une route = changer « target » (ConfigMap Kubernetes).
 */
@ConfigurationProperties(prefix = "orderflow.migration")
public record MigrationProperties(URI legacyUri, List<FeatureRoute> routes) {

    public enum Target { LEGACY, NEW }

    /**
     * @param feature    nom fonctionnel (ex. « prise-de-commande »)
     * @param path       chemin public exposé par la passerelle (ex. /api/orders/**)
     * @param target     cible actuelle
     * @param newUri     URI du nouveau service
     * @param legacyPath préfixe du chemin côté legacy quand target = LEGACY (ex. /oms/orders)
     */
    public record FeatureRoute(String feature, String path, Target target, URI newUri, String legacyPath) {
    }
}
