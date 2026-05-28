package com.atelie.ecommerce.arch;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

@DisplayName("Clean Architecture - Validação de Dependências")
class CleanArchitectureDDTTest {

	private final JavaClasses classes = new ClassFileImporter().importPackages("com.atelie.ecommerce");

	@Test
	@DisplayName("Application não deve importar classes de API (DTOs)")
	void applicationShouldNotImportApiClasses() {
		ArchRule rule = noClasses().that().resideInAPackage("com.atelie.ecommerce.application..").should()
				.dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.api..");

		rule.check(classes);
	}

	@Test
	@DisplayName("Infrastructure não deve importar classes de API")
	void infrastructureShouldNotImportApiClasses() {
		ArchRule rule = noClasses().that().resideInAPackage("com.atelie.ecommerce.infrastructure..").should()
				.dependOnClassesThat().resideInAPackage("com.atelie.ecommerce.api..");

		rule.check(classes);
	}
}
