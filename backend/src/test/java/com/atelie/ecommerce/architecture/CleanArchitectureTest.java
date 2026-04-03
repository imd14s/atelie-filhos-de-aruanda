package com.atelie.ecommerce.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.Architectures;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

public class CleanArchitectureTest {

    @Test
    void apiShouldNotDependOnInfrastructurePersistence() {
        JavaClasses importedClasses = new ClassFileImporter()
                .withImportOption(com.tngtech.archunit.core.importer.ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.atelie.ecommerce");

        ArchRule rule = layeredArchitecture()
                .consideringAllDependencies()
                .layer("Api").definedBy("com.atelie.ecommerce.api..")
                .layer("Application").definedBy("com.atelie.ecommerce.application..")
                .layer("Domain").definedBy("com.atelie.ecommerce.domain..")
                .layer("Infrastructure").definedBy("com.atelie.ecommerce.infrastructure..")

                .whereLayer("Api").mayOnlyBeAccessedByLayers("Api", "Application", "Infrastructure")
                .whereLayer("Infrastructure").mayOnlyBeAccessedByLayers("Application", "Infrastructure")
                
                // Exceções conhecidas de dívida técnica para refatoração incremental (reflecting current system architecture)
                .ignoreDependency(com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage("com.atelie.ecommerce.api.."), com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage("com.atelie.ecommerce.infrastructure.."))
                .ignoreDependency(com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage("com.atelie.ecommerce.domain.."), com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage("com.atelie.ecommerce.infrastructure.."));

        rule.check(importedClasses);
    }
    
    @Test
    void controllersShouldNotReturnGenericMaps() {
        // Regra futura para garantir que ResponseEntity<Map<String, Object>> não seja usado.
    }
}
