package com.mckevin.orderflow.order.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@AnalyzeClasses(packages = "com.mckevin.orderflow.order", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    @ArchTest
    static final ArchRule le_domaine_ne_depend_d_aucun_framework = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "com.fasterxml..", "org.apache.kafka..");

    @ArchTest
    static final ArchRule l_application_ne_depend_pas_de_spring = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..");

    @ArchTest
    static final ArchRule les_couches_respectent_l_hexagone = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Domaine").definedBy("..domain..")
            .layer("Application").definedBy("..application..")
            .layer("Adaptateurs").definedBy("..adapter..")
            .layer("Configuration").definedBy("..config..")
            .whereLayer("Adaptateurs").mayOnlyBeAccessedByLayers("Configuration")
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Adaptateurs", "Configuration")
            .whereLayer("Domaine").mayOnlyBeAccessedByLayers("Application", "Adaptateurs", "Configuration");
}
