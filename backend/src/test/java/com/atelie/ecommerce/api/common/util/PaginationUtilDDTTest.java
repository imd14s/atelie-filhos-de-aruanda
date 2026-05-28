package com.atelie.ecommerce.api.common.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@DisplayName("PaginationUtil DDT Tests")
class PaginationUtilDDTTest {

	@ParameterizedTest(name = "{0}")
	@MethodSource("paginationScenarios")
	@DisplayName("[DDT] createPageable logic verification")
	void createPageable_Scenarios(PaginationScenario scenario) {
		Pageable pageable = PaginationUtil.createPageable(scenario.page, scenario.size, scenario.sort);

		assertNotNull(pageable);
		assertEquals(scenario.expectedPage, pageable.getPageNumber());
		assertEquals(scenario.expectedSize, pageable.getPageSize());

		if (scenario.expectedSortField != null) {
			Sort.Order order = pageable.getSort().getOrderFor(scenario.expectedSortField);
			assertNotNull(order);
			assertEquals(scenario.expectedDirection, order.getDirection());
		} else {
			assertTrue(pageable.getSort().isUnsorted());
		}
	}

	private static Stream<Arguments> paginationScenarios() {
		return Stream.of(
				// [CF] Caminho Feliz
				Arguments.of(new PaginationScenario("CF-01", "Valores válidos padrão", 0, 20, "name,asc", 0, 20, "name", Sort.Direction.ASC)),
				Arguments.of(new PaginationScenario("CF-02", "Página 5, size 30", 5, 30, "createdAt,desc", 5, 30, "createdAt", Sort.Direction.DESC)),
				
				// [BC] Boundary Cases - Size
				Arguments.of(new PaginationScenario("BC-01", "Size 0 -> Size mínimo (10)", 0, 0, null, 0, 10, null, null)),
				Arguments.of(new PaginationScenario("BC-02", "Size 1000 -> Size máximo (50)", 0, 1000, null, 0, 50, null, null)),
				
				// [FE] Fallback / Erros
				Arguments.of(new PaginationScenario("FE-01", "Page negativo -> Page 0", -1, 20, null, 0, 20, null, null)),
				Arguments.of(new PaginationScenario("FE-02", "Sort inválido -> Sem ordenação", 0, 20, "invalid-format", 0, 20, null, null)),
				Arguments.of(new PaginationScenario("FE-03", "Sort nulo -> Sem ordenação", 0, 20, null, 0, 20, null, null))
		);
	}

	record PaginationScenario(
			String id,
			String description,
			int page,
			int size,
			String sort,
			int expectedPage,
			int expectedSize,
			String expectedSortField,
			Sort.Direction expectedDirection
	) {
		@Override
		public String toString() {
			return id + " - " + description;
		}
	}
}
