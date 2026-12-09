package com.mckevin.orderflow.gateway;

import com.mckevin.orderflow.gateway.MigrationProperties.FeatureRoute;
import com.mckevin.orderflow.gateway.MigrationProperties.Target;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Construit les routes à partir du plan de migration. */
@Configuration
public class StranglerRoutes {

    @Bean
    RouteLocator stranglerRouteLocator(RouteLocatorBuilder builder, MigrationProperties migration) {
        RouteLocatorBuilder.Builder routes = builder.routes();
        for (FeatureRoute route : migration.routes()) {
            routes.route(route.feature(), r -> r.path(route.path())
                    .filters(f -> {
                        f.addResponseHeader("X-Migration-Feature", route.feature());
                        f.addResponseHeader("X-Migration-Target", route.target().name());
                        if (route.target() == Target.LEGACY) {
                            String publicPrefix = route.path().replace("/**", "");
                            f.rewritePath(publicPrefix + "(?<rest>.*)", route.legacyPath() + "${rest}");
                        }
                        return f;
                    })
                    .uri(route.target() == Target.LEGACY ? migration.legacyUri() : route.newUri()));
        }
        return routes.build();
    }
}
