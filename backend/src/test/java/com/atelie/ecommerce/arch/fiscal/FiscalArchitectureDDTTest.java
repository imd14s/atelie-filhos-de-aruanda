package com.atelie.ecommerce.arch.fiscal;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@DisplayName("Fiscal Architecture - Validação de Dependências")
class FiscalArchitectureDDTTest {

    private final JavaClasses classes = new ClassFileImporter()
        .importPackages("com.atelie.ecommerce");

    @Test
    @DisplayName("Fiscal services não devem importar DTOs da API")
    void fiscalServicesShouldNotImportApiDtos() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.atelie.ecommerce.application.service.fiscal..")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.application.dto..");
        
        rule.check(classes);
    }

    @Test
    @DisplayName("MelhorEnvioAuthService não deve importar DTOs da API")
    void melhorEnvioAuthShouldNotImportApiDtos() {
        ArchRule rule = noClasses()
            .that().haveFullyQualifiedName("com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.application.dto..");
        
        rule.check(classes);
    }

    @Test
    @DisplayName("FiscalProviderFactory não deve importar DTOs da API")
    void fiscalProviderFactoryShouldNotImportApiDtos() {
        ArchRule rule = noClasses()
            .that().haveFullyQualifiedName("com.atelie.ecommerce.application.service.fiscal.FiscalProviderFactory")
            .should().dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.application.dto..");
        
        rule.check(classes);
    }
}
