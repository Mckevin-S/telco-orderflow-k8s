package com.mckevin.orderflow.gateway;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** État de la migration, affiché dans le back-office Angular. */
@RestController
public class MigrationStatusController {

    private final MigrationProperties migration;

    public MigrationStatusController(MigrationProperties migration) {
        this.migration = migration;
    }

    @GetMapping("/migration/routes")
    public Map<String, Object> routes() {
        List<Map<String, String>> routes = migration.routes().stream()
                .map(r -> Map.of("feature", r.feature(), "path", r.path(), "target", r.target().name()))
                .toList();
        long migrated = migration.routes().stream().filter(r -> r.target() == MigrationProperties.Target.NEW).count();
        return Map.of(
                "routes", routes,
                "migrated", migrated,
                "total", migration.routes().size(),
                "progressPercent", migration.routes().isEmpty() ? 0 : migrated * 100 / migration.routes().size());
    }
}
