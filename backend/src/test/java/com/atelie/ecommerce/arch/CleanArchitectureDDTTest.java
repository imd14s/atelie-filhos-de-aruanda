package com.atelie.ecommerce.arch;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.lang.conditions.ArchPredicates.are;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@DisplayName("Clean Architecture - Validação de Dependências")
class CleanArchitectureDDTTest {

    private final JavaClasses classes = new ClassFileImporter()
        .importPackages("com.atelie.ecommerce");

    @Test
    @DisplayName("Application não deve importar classes de API (DTOs)")
    void applicationShouldNotImportApiClasses() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.atelie.ecommerce.application..")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.api..");
        
        rule.check(classes);
    }

    @Test
    @DisplayName("Infrastructure não deve importar classes de API")
    void infrastructureShouldNotImportApiClasses() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.atelie.ecommerce.infrastructure..")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.api..");
        
        rule.check(classes);
    }
}
