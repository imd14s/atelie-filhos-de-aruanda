package com.atelie.ecommerce.arch.marketing;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@DisplayName("Marketing Architecture - Validação de Dependências")
class MarketingArchitectureDDTTest {

    private final JavaClasses classes = new ClassFileImporter()
        .importPackages("com.atelie.ecommerce");

    @Test
    @DisplayName("Marketing services não devem importar DTOs da API")
    void marketingServicesShouldNotImportApiDtos() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.atelie.ecommerce.application.service.marketing..")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.application.dto..");
        
        rule.check(classes);
    }

    @Test
    @DisplayName("MarketingMetricsService não deve importar MarketingMetricsResponse")
    void marketingMetricsShouldNotImportApiDtos() {
        ArchRule rule = noClasses()
            .that().haveFullyQualifiedName("com.atelie.ecommerce.application.service.marketing.MarketingMetricsService")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.application.dto.marketing..");
        
        rule.check(classes);
    }
}
