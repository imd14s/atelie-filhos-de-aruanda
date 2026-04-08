package com.atelie.ecommerce.arch.shipping;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@DisplayName("Shipping Architecture - Validação de Dependências")
class ShippingArchitectureDDTTest {

    private final JavaClasses classes = new ClassFileImporter()
        .importPackages("com.atelie.ecommerce");

    @Test
    @DisplayName("Application shipping não deve importar DTOs da API")
    void applicationShippingShouldNotImportApiDtos() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.atelie.ecommerce.application.service.shipping..")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.application.dto.shipping..");
        
        rule.check(classes);
    }

    @Test
    @DisplayName("Application order não deve importar DTOs de shipping da API")
    void applicationOrderShouldNotImportApiShippingDtos() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.atelie.ecommerce.application.service.order..")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.application.dto.shipping..");
        
        rule.check(classes);
    }

    @Test
    @DisplayName("ShippingService deve usar VOs do domínio")
    void shippingServiceShouldUseDomainVos() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.atelie.ecommerce.application.service.shipping..")
            .should().dependOnClassesThat().resideInAPackage("..api..dto..");
        
        rule.check(classes);
    }
}
