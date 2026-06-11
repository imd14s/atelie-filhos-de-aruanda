package com.atelie.ecommerce.infrastructure.persistence.marketing;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Sql(scripts = "/db/coupon_value_constraints.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class CouponRepositoryTest {

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JpaCouponRepository repository;

	record ConstraintTestCase(String description, String code, CouponType type, BigDecimal value,
			Class<? extends Throwable> expectedException) {
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("constraintScenarios")
	void constraints_Ddt(ConstraintTestCase testCase) {
		CouponEntity entity = CouponEntity.builder().code(testCase.code).type(testCase.type).value(testCase.value)
				.build();

		if (testCase.expectedException != null) {
			assertThrows(testCase.expectedException, () -> {
				entityManager.persistAndFlush(entity);
			});
		} else {
			assertDoesNotThrow(() -> {
				entityManager.persistAndFlush(entity);
			});
		}
	}

        static Stream<Arguments> constraintScenarios() {
                return Stream.of(
                        Arguments.of(new ConstraintTestCase("Sucesso - FIXED R$10", "VALOR10", CouponType.FIXED, BigDecimal.TEN, null)),
                        Arguments.of(new ConstraintTestCase("Sucesso - PERCENTAGE 20%", "PCT20", CouponType.PERCENTAGE, BigDecimal.valueOf(20), null)),
                        Arguments.of(new ConstraintTestCase("Sucesso - PERCENTAGE exatamente 25%", "PCT25", CouponType.PERCENTAGE, new BigDecimal("25"), null)),
                        Arguments.of(new ConstraintTestCase("Sucesso - FIXED exatamente R$15", "FIX15", CouponType.FIXED, new BigDecimal("15"), null)),
                        Arguments.of(new ConstraintTestCase("Erro: Código Nulo", null, CouponType.FIXED, BigDecimal.TEN, jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: Tipo Nulo", "TIPO_NULL", null, BigDecimal.TEN, jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: Valor Nulo", "VAL_NULL", CouponType.FIXED, null, jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: PERCENTAGE acima de 25%", "PCT26", CouponType.PERCENTAGE, new BigDecimal("26"), jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: PERCENTAGE valor zero", "PCTZERO", CouponType.PERCENTAGE, BigDecimal.ZERO, jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: PERCENTAGE valor negativo", "PCTNEG", CouponType.PERCENTAGE, new BigDecimal("-1"), jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: FIXED acima de R$15", "FIX16", CouponType.FIXED, new BigDecimal("16"), jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: FIXED valor zero", "FIXZERO", CouponType.FIXED, BigDecimal.ZERO, jakarta.persistence.PersistenceException.class)),
                        Arguments.of(new ConstraintTestCase("Erro: FIXED valor negativo", "FIXNEG", CouponType.FIXED, new BigDecimal("-1"), jakarta.persistence.PersistenceException.class))
                );
        }

	@Test
	@DisplayName("Erro: Código Duplicado")
	void duplicateCode_ThrowsException() {
		CouponEntity c1 = CouponEntity.builder().code("DUP123").type(CouponType.FIXED).value(BigDecimal.TEN).build();
		entityManager.persistAndFlush(c1);

		CouponEntity c2 = CouponEntity.builder().code("DUP123").type(CouponType.PERCENTAGE).value(BigDecimal.valueOf(5))
				.build();

		assertThrows(jakarta.persistence.PersistenceException.class, () -> {
			entityManager.persistAndFlush(c2);
		});
	}
}
