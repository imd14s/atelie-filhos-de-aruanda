package com.atelie.ecommerce.infrastructure.fiscal.sefaz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.fiscal.FiscalFixtures;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNota;

/**
 * Testes da montagem da NF-e de emitente MEI conforme MOC 7.0 e NT 2024.001 /
 * NT 2026.005. O XML gerado pela biblioteca falha em {@code toString()} se algum
 * campo obrigatório ficar vazio, então todos os cenários também garantem que o
 * documento está completo.
 */
class NfeDocumentBuilderDDTTest {

	@ParameterizedTest(name = "{0}")
	@MethodSource("xmlScenarios")
	@DisplayName("DDT: XML da NF-e segue as regras do MEI")
	void build_ShouldFollowMeiRules(String scenario, FiscalEnvironment environment, InvoiceDraft draft,
			List<String> expectedFragments, List<String> forbiddenFragments) {
		NFNota nota = NfeDocumentBuilder.build(FiscalFixtures.readySettings(environment), draft, 10L,
				FiscalFixtures.NOW);

		String xml = nota.toString();

		expectedFragments.forEach(
				fragment -> assertTrue(xml.contains(fragment), scenario + " - esperado no XML: " + fragment));
		forbiddenFragments.forEach(
				fragment -> assertFalse(xml.contains(fragment), scenario + " - não deveria haver: " + fragment));
	}

	/**
	 * Cenários de montagem da nota.
	 *
	 * @return cenários
	 */
	static Stream<Arguments> xmlScenarios() {
		return Stream.of(
				Arguments.of("X01 venda online dentro de SP em homologação", FiscalEnvironment.HOMOLOGATION,
						FiscalFixtures.readyDraft(),
						List.of("<CRT>4</CRT>", "<CSOSN>102</CSOSN>", "<CFOP>5102</CFOP>", "<idDest>1</idDest>",
								"<tpAmb>2</tpAmb>", "<mod>55</mod>", "<nNF>10</nNF>", "<indFinal>1</indFinal>",
								"<indPres>2</indPres>", "<indIntermed>0</indIntermed>", "<indIEDest>9</indIEDest>",
								"<xNome>" + NfeDocumentBuilder.HOMOLOGATION_RECIPIENT_NAME + "</xNome>",
								"<CPF>" + FiscalFixtures.VALID_CPF + "</CPF>", "<cEAN>SEM GTIN</cEAN>",
								"<cEAN>7891234567895</cEAN>", "<vProd>70.00</vProd>", "<vFrete>20.00</vFrete>",
								"<vDesc>7.00</vDesc>", "<vNF>83.00</vNF>", "<tPag>17</tPag>", "<vPag>83.00</vPag>",
								"<modFrete>0</modFrete>", "<CST>07</CST>", "<fone>11988887777</fone>"),
						List.of("IBSCBS", "ICMSUFDest", "Maria da Silva")),
				Arguments.of("X02 venda para outra UF usa CFOP 6102", FiscalEnvironment.HOMOLOGATION,
						FiscalFixtures.draftTo(FiscalFixtures.rioAddress(), false),
						List.of("<CFOP>6102</CFOP>", "<idDest>2</idDest>", "<UF>RJ</UF>"),
						List.of("<CFOP>5102</CFOP>", "ICMSUFDest")),
				Arguments.of("X03 produção usa o nome real do cliente", FiscalEnvironment.PRODUCTION,
						FiscalFixtures.readyDraft(), List.of("<tpAmb>1</tpAmb>", "<xNome>Maria da Silva</xNome>"),
						List.of(NfeDocumentBuilder.HOMOLOGATION_RECIPIENT_NAME)),
				Arguments.of("X04 venda presencial não informa intermediador", FiscalEnvironment.HOMOLOGATION,
						FiscalFixtures.draftTo(FiscalFixtures.saoPauloAddress(), true), List.of("<indPres>1</indPres>"),
						List.of("<indIntermed>")));
	}

	@Test
	@DisplayName("X05: frete e desconto rateados fecham exatamente o total")
	void prorate_ShouldCloseTotal() {
		List<BigDecimal> shares = NfeDocumentBuilder.prorate(new BigDecimal("10.00"),
				List.of(new BigDecimal("33.33"), new BigDecimal("33.33"), new BigDecimal("33.34")));

		assertEquals(0, new BigDecimal("10.00").compareTo(shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add)));
		assertEquals(3, shares.size());
	}

	@Test
	@DisplayName("X06: GTIN inválido vira SEM GTIN")
	void normalizeGtin_ShouldFallbackToNoGtin() {
		assertEquals("SEM GTIN", NfeDocumentBuilder.normalizeGtin("123"));
		assertEquals("SEM GTIN", NfeDocumentBuilder.normalizeGtin(null));
		assertEquals("7891234567895", NfeDocumentBuilder.normalizeGtin("789-1234567895"));
	}
}
