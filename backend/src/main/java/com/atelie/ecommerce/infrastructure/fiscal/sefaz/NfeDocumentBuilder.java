package com.atelie.ecommerce.infrastructure.fiscal.sefaz;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.atelie.ecommerce.domain.fiscal.model.FiscalDataValidator;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceAddress;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceItem;
import com.atelie.ecommerce.domain.fiscal.model.InvoicePaymentMethod;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceRecipient;
import com.fincatto.documentofiscal.DFAmbiente;
import com.fincatto.documentofiscal.DFModelo;
import com.fincatto.documentofiscal.DFUnidadeFederativa;
import com.fincatto.documentofiscal.nfe.NFTipoEmissao;
import com.fincatto.documentofiscal.nfe400.classes.NFEndereco;
import com.fincatto.documentofiscal.nfe400.classes.NFFinalidade;
import com.fincatto.documentofiscal.nfe400.classes.NFModalidadeFrete;
import com.fincatto.documentofiscal.nfe400.classes.NFNotaInfoSituacaoTributariaCOFINS;
import com.fincatto.documentofiscal.nfe400.classes.NFNotaInfoSituacaoTributariaPIS;
import com.fincatto.documentofiscal.nfe400.classes.NFNotaSituacaoOperacionalSimplesNacional;
import com.fincatto.documentofiscal.nfe400.classes.NFOrigem;
import com.fincatto.documentofiscal.nfe400.classes.NFProcessoEmissor;
import com.fincatto.documentofiscal.nfe400.classes.NFProdutoCompoeValorNota;
import com.fincatto.documentofiscal.nfe400.classes.NFRegimeTributario;
import com.fincatto.documentofiscal.nfe400.classes.NFTipo;
import com.fincatto.documentofiscal.nfe400.classes.NFTipoImpressao;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFIdentificadorLocalDestinoOperacao;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFIndicadorIEDestinatario;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFIndicadorIntermediador;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFIndicadorPresencaComprador;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFMeioPagamento;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNota;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfo;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoDestinatario;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoEmitente;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoFormaPagamento;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoICMSTotal;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoIdentificacao;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoInformacoesAdicionais;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItem;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemImposto;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemImpostoCOFINS;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemImpostoCOFINSNaoTributavel;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemImpostoICMS;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemImpostoICMSSN102;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemImpostoPIS;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemImpostoPISNaoTributado;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoItemProduto;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoPagamento;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoTotal;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFNotaInfoTransporte;
import com.fincatto.documentofiscal.nfe400.classes.nota.NFOperacaoConsumidorFinal;
import com.fincatto.documentofiscal.nfe400.utils.NFGeraChave;

/**
 * Monta a NF-e modelo 55 (leiaute 4.00) de um emitente MEI a partir do rascunho
 * da nota.
 *
 * <p>
 * Regras oficiais aplicadas (MOC 7.0 Anexo I + NTs vigentes):
 * </p>
 * <ul>
 * <li>CRT = 4 (MEI) — NT 2024.001.</li>
 * <li>ICMS pelo grupo ICMSSN102 com CSOSN 102 e CFOP 5102 (dentro da UF) ou
 * 6102 (outra UF) — regras N12a-80 e N12a-90 da NT 2024.001.</li>
 * <li>Sem grupo ICMSUFDest para MEI (regra NA01-20 alterada pela NT
 * 2024.001).</li>
 * <li>Sem grupo IBSCBS para MEI — NT 2026.005, item 2.3.</li>
 * <li>PIS/COFINS não tributados (CST 07), sem débito no documento do Simples
 * Nacional.</li>
 * <li>Em homologação o nome do destinatário é substituído pelo texto exigido
 * pela Sefaz.</li>
 * </ul>
 */
public final class NfeDocumentBuilder {

	/** Nome obrigatório do destinatário em homologação (MOC 7.0). */
	public static final String HOMOLOGATION_RECIPIENT_NAME = "NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL";

	/** CFOP de venda dentro da UF para MEI. */
	public static final String CFOP_IN_STATE = "5102";

	/** CFOP de venda para outra UF para MEI. */
	public static final String CFOP_OUT_OF_STATE = "6102";

	private static final String NO_GTIN = "SEM GTIN";
	private static final String APPLICATION_VERSION = "atelie-1.0";
	private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

	/**
	 * Classe utilitária: não instanciável.
	 */
	private NfeDocumentBuilder() {
	}

	/**
	 * Monta a nota pronta para ser assinada e transmitida.
	 *
	 * @param settings      configuração do emitente
	 * @param draft         rascunho completo da nota
	 * @param invoiceNumber número reservado
	 * @param issuedAt      data/hora de emissão
	 * @return nota da biblioteca NF-e
	 */
	public static NFNota build(FiscalSettings settings, InvoiceDraft draft, long invoiceNumber,
			OffsetDateTime issuedAt) {
		DFUnidadeFederativa issuerState = DFUnidadeFederativa.valueOfCodigo(settings.address().stateCode());
		DFUnidadeFederativa recipientState = DFUnidadeFederativa
				.valueOfCodigo(draft.recipient().address().stateCode());
		boolean inState = issuerState == recipientState;
		boolean homologation = settings.environment() == FiscalEnvironment.HOMOLOGATION;

		NFNotaInfo info = new NFNotaInfo();
		info.setVersao(new BigDecimal("4.00"));
		info.setIdentificacao(buildIdentification(settings, draft, invoiceNumber, issuedAt, issuerState, inState));
		info.setEmitente(buildIssuer(settings));
		info.setDestinatario(buildRecipient(draft.recipient(), homologation));
		List<NFNotaInfoItem> items = buildItems(draft, inState ? CFOP_IN_STATE : CFOP_OUT_OF_STATE);
		info.setItens(items);
		info.setTotal(buildTotal(draft));
		info.setTransporte(buildTransport(draft));
		info.setPagamento(buildPayment(draft));
		String additional = joinAdditionalInfo(settings.additionalInfo(), draft.additionalInfo());
		if (additional != null) {
			NFNotaInfoInformacoesAdicionais additionalInfo = new NFNotaInfoInformacoesAdicionais();
			additionalInfo.setInformacoesComplementaresInteresseContribuinte(additional);
			info.setInformacoesAdicionais(additionalInfo);
		}
		NFNota nota = new NFNota();
		nota.setInfo(info);
		assignAccessKey(nota);
		return nota;
	}

	/**
	 * Gera o código numérico, o dígito verificador e a chave de acesso da nota
	 * (mesmo cálculo que a biblioteca faz no envio). Ter a chave antes de
	 * transmitir permite localizar a nota na Sefaz se a resposta se perder.
	 *
	 * @param nota nota montada
	 */
	private static void assignAccessKey(NFNota nota) {
		NFGeraChave keyGenerator = new NFGeraChave(nota);
		nota.getInfo().getIdentificacao().setCodigoRandomico(keyGenerator.geraCodigoRandomico());
		nota.getInfo().getIdentificacao().setDigitoVerificador(keyGenerator.getDV());
		nota.getInfo().setIdentificador(keyGenerator.getChaveAcesso());
	}

	/**
	 * Converte o ambiente do domínio para o da biblioteca.
	 *
	 * @param environment ambiente do domínio
	 * @return ambiente da biblioteca
	 */
	public static DFAmbiente toLibraryEnvironment(FiscalEnvironment environment) {
		return environment == FiscalEnvironment.PRODUCTION ? DFAmbiente.PRODUCAO : DFAmbiente.HOMOLOGACAO;
	}

	/**
	 * Monta o grupo B (identificação da NF-e).
	 *
	 * @param settings      configuração
	 * @param draft         rascunho
	 * @param invoiceNumber número
	 * @param issuedAt      emissão
	 * @param issuerState   UF do emitente
	 * @param inState       operação dentro da UF
	 * @return identificação
	 */
	private static NFNotaInfoIdentificacao buildIdentification(FiscalSettings settings, InvoiceDraft draft,
			long invoiceNumber, OffsetDateTime issuedAt, DFUnidadeFederativa issuerState, boolean inState) {
		NFNotaInfoIdentificacao identification = new NFNotaInfoIdentificacao();
		identification.setUf(issuerState);
		identification.setNaturezaOperacao(limit(settings.operationNature(), 60));
		identification.setModelo(DFModelo.NFE);
		identification.setSerie(String.valueOf(settings.invoiceSeries()));
		identification.setNumeroNota(String.valueOf(invoiceNumber));
		identification.setDataHoraEmissao(toZoned(issuedAt));
		identification.setTipo(NFTipo.SAIDA);
		identification.setIdentificadorLocalDestinoOperacao(inState ? NFIdentificadorLocalDestinoOperacao.OPERACAO_INTERNA
				: NFIdentificadorLocalDestinoOperacao.OPERACAO_INTERESTADUAL);
		identification.setCodigoMunicipio(settings.address().cityIbgeCode());
		identification.setTipoImpressao(NFTipoImpressao.DANFE_NORMAL_RETRATO);
		identification.setTipoEmissao(NFTipoEmissao.EMISSAO_NORMAL);
		identification.setAmbiente(toLibraryEnvironment(settings.environment()));
		identification.setFinalidade(NFFinalidade.NORMAL);
		identification.setOperacaoConsumidorFinal(NFOperacaoConsumidorFinal.SIM);
		identification.setIndicadorPresencaComprador(draft.inPerson() ? NFIndicadorPresencaComprador.OPERACAO_PRESENCIAL
				: NFIndicadorPresencaComprador.OPERACAO_NAO_PRESENCIAL_INTERNET);
		if (!draft.inPerson()) {
			identification.setIndIntermed(NFIndicadorIntermediador.OPERACAO_SEM_INTERMEDIADOR);
		}
		identification.setProgramaEmissor(NFProcessoEmissor.CONTRIBUINTE);
		identification.setVersaoEmissor(APPLICATION_VERSION);
		return identification;
	}

	/**
	 * Monta o grupo C (emitente MEI, CRT 4).
	 *
	 * @param settings configuração
	 * @return emitente
	 */
	private static NFNotaInfoEmitente buildIssuer(FiscalSettings settings) {
		NFNotaInfoEmitente issuer = new NFNotaInfoEmitente();
		issuer.setCnpj(FiscalDataValidator.digitsOnly(settings.companyDocument()));
		issuer.setRazaoSocial(limit(settings.legalName(), 60));
		if (settings.tradeName() != null && !settings.tradeName().isBlank()) {
			issuer.setNomeFantasia(limit(settings.tradeName(), 60));
		}
		NFEndereco address = toAddress(settings.address(), settings.phone());
		issuer.setEndereco(address);
		issuer.setInscricaoEstadual(FiscalDataValidator.digitsOnly(settings.stateRegistration()));
		issuer.setRegimeTributario(NFRegimeTributario.MEI);
		return issuer;
	}

	/**
	 * Monta o grupo E (destinatário consumidor final não contribuinte).
	 *
	 * @param recipient    destinatário
	 * @param homologation ambiente de homologação
	 * @return destinatário
	 */
	private static NFNotaInfoDestinatario buildRecipient(InvoiceRecipient recipient, boolean homologation) {
		NFNotaInfoDestinatario destination = new NFNotaInfoDestinatario();
		String document = FiscalDataValidator.digitsOnly(recipient.document());
		if (document.length() == 14) {
			destination.setCnpj(document);
		} else {
			destination.setCpf(document);
		}
		destination.setRazaoSocial(homologation ? HOMOLOGATION_RECIPIENT_NAME : limit(recipient.name(), 60));
		destination.setEndereco(toAddress(recipient.address(), recipient.phone()));
		destination.setIndicadorIEDestinatario(NFIndicadorIEDestinatario.NAO_CONTRIBUINTE);
		if (recipient.email() != null && recipient.email().contains("@") && recipient.email().length() <= 60) {
			destination.setEmail(recipient.email().trim());
		}
		return destination;
	}

	/**
	 * Monta os itens (grupo H/I/M/N/Q/S) com frete e desconto rateados.
	 *
	 * @param draft rascunho
	 * @param cfop  CFOP da operação
	 * @return itens da nota
	 */
	private static List<NFNotaInfoItem> buildItems(InvoiceDraft draft, String cfop) {
		List<InvoiceItem> sourceItems = draft.items();
		List<BigDecimal> grossValues = sourceItems.stream().map(InvoiceItem::grossValue).toList();
		List<BigDecimal> shippingShares = prorate(InvoiceDraft.safeAmount(draft.shippingAmount()), grossValues);
		List<BigDecimal> discountShares = prorate(InvoiceDraft.safeAmount(draft.discountAmount()), grossValues);
		List<NFNotaInfoItem> items = new ArrayList<>();
		for (int index = 0; index < sourceItems.size(); index++) {
			InvoiceItem source = sourceItems.get(index);
			NFNotaInfoItemProduto product = new NFNotaInfoItemProduto();
			product.setCodigo(limit(source.code(), 60));
			String gtin = normalizeGtin(source.gtin());
			product.setCodigoDeBarrasGtin(gtin);
			product.setCodigoDeBarrasGtinTributavel(gtin);
			product.setDescricao(limit(source.description(), 120));
			product.setNcm(FiscalDataValidator.digitsOnly(source.ncmCode()));
			product.setCfop(cfop);
			product.setUnidadeComercial("UN");
			product.setQuantidadeComercial(source.quantity().setScale(4, RoundingMode.HALF_UP));
			product.setValorUnitario(source.unitPrice().setScale(10, RoundingMode.HALF_UP));
			product.setValorTotalBruto(grossValues.get(index));
			product.setUnidadeTributavel("UN");
			product.setQuantidadeTributavel(source.quantity().setScale(4, RoundingMode.HALF_UP));
			product.setValorUnitarioTributavel(source.unitPrice().setScale(10, RoundingMode.HALF_UP));
			product.setCompoeValorNota(NFProdutoCompoeValorNota.SIM);
			if (shippingShares.get(index).signum() > 0) {
				product.setValorFrete(shippingShares.get(index));
			}
			if (discountShares.get(index).signum() > 0) {
				product.setValorDesconto(discountShares.get(index));
			}
			NFNotaInfoItem item = new NFNotaInfoItem();
			item.setNumeroItem(index + 1);
			item.setProduto(product);
			item.setImposto(buildTaxes());
			items.add(item);
		}
		return items;
	}

	/**
	 * Monta os impostos do item para MEI: ICMSSN102 (CSOSN 102), PIS e COFINS CST
	 * 07.
	 *
	 * @return impostos do item
	 */
	private static NFNotaInfoItemImposto buildTaxes() {
		NFNotaInfoItemImpostoICMSSN102 simplesIcms = new NFNotaInfoItemImpostoICMSSN102();
		simplesIcms.setOrigem(NFOrigem.NACIONAL);
		simplesIcms.setSituacaoOperacaoSN(NFNotaSituacaoOperacionalSimplesNacional.CSOSN_102);
		NFNotaInfoItemImpostoICMS icmsGroup = new NFNotaInfoItemImpostoICMS();
		icmsGroup.setIcmssn102(simplesIcms);

		NFNotaInfoItemImpostoPISNaoTributado pisExempt = new NFNotaInfoItemImpostoPISNaoTributado();
		pisExempt.setSituacaoTributaria(NFNotaInfoSituacaoTributariaPIS.CST_07);
		NFNotaInfoItemImpostoPIS pisGroup = new NFNotaInfoItemImpostoPIS();
		pisGroup.setNaoTributado(pisExempt);

		NFNotaInfoItemImpostoCOFINSNaoTributavel cofinsExempt = new NFNotaInfoItemImpostoCOFINSNaoTributavel();
		cofinsExempt.setSituacaoTributaria(NFNotaInfoSituacaoTributariaCOFINS.CST_07);
		NFNotaInfoItemImpostoCOFINS cofinsGroup = new NFNotaInfoItemImpostoCOFINS();
		cofinsGroup.setNaoTributavel(cofinsExempt);

		NFNotaInfoItemImposto taxes = new NFNotaInfoItemImposto();
		taxes.setIcms(icmsGroup);
		taxes.setPis(pisGroup);
		taxes.setCofins(cofinsGroup);
		return taxes;
	}

	/**
	 * Monta o grupo W (totais), sem destaque de ICMS para MEI.
	 *
	 * @param draft rascunho
	 * @return totais
	 */
	private static NFNotaInfoTotal buildTotal(InvoiceDraft draft) {
		NFNotaInfoICMSTotal icmsTotal = new NFNotaInfoICMSTotal();
		icmsTotal.setBaseCalculoICMS(BigDecimal.ZERO);
		icmsTotal.setValorTotalICMS(BigDecimal.ZERO);
		icmsTotal.setValorICMSDesonerado(BigDecimal.ZERO);
		icmsTotal.setBaseCalculoICMSST(BigDecimal.ZERO);
		icmsTotal.setValorTotalICMSST(BigDecimal.ZERO);
		icmsTotal.setValorTotalDosProdutosServicos(draft.productsTotal());
		icmsTotal.setValorTotalFrete(InvoiceDraft.safeAmount(draft.shippingAmount()));
		icmsTotal.setValorTotalSeguro(BigDecimal.ZERO);
		icmsTotal.setValorTotalDesconto(InvoiceDraft.safeAmount(draft.discountAmount()));
		icmsTotal.setValorTotalII(BigDecimal.ZERO);
		icmsTotal.setValorTotalIPI(BigDecimal.ZERO);
		icmsTotal.setValorPIS(BigDecimal.ZERO);
		icmsTotal.setValorCOFINS(BigDecimal.ZERO);
		icmsTotal.setOutrasDespesasAcessorias(BigDecimal.ZERO);
		icmsTotal.setValorTotalFundoCombatePobreza(BigDecimal.ZERO);
		icmsTotal.setValorTotalFundoCombatePobrezaST(BigDecimal.ZERO);
		icmsTotal.setValorTotalFundoCombatePobrezaSTRetido(BigDecimal.ZERO);
		icmsTotal.setValorTotalIPIDevolvido(BigDecimal.ZERO);
		icmsTotal.setValorTotalNFe(draft.invoiceTotal());
		NFNotaInfoTotal total = new NFNotaInfoTotal();
		total.setIcmsTotal(icmsTotal);
		return total;
	}

	/**
	 * Monta o grupo X (transporte): frete por conta do remetente quando há envio,
	 * ou sem ocorrência de transporte na venda presencial sem frete.
	 *
	 * @param draft rascunho
	 * @return transporte
	 */
	private static NFNotaInfoTransporte buildTransport(InvoiceDraft draft) {
		NFNotaInfoTransporte transport = new NFNotaInfoTransporte();
		boolean hasShipping = InvoiceDraft.safeAmount(draft.shippingAmount()).signum() > 0 || !draft.inPerson();
		transport.setModalidadeFrete(hasShipping ? NFModalidadeFrete.CONTRATACAO_POR_CONTA_DO_REMETENTE
				: NFModalidadeFrete.SEM_OCORRENCIA_TRANSPORTE);
		return transport;
	}

	/**
	 * Monta o grupo YA (pagamento) com o valor total da nota.
	 *
	 * @param draft rascunho
	 * @return pagamento
	 */
	private static NFNotaInfoPagamento buildPayment(InvoiceDraft draft) {
		InvoicePaymentMethod method = draft.paymentMethod() == null ? InvoicePaymentMethod.OTHER
				: draft.paymentMethod();
		NFNotaInfoFormaPagamento detail = new NFNotaInfoFormaPagamento();
		detail.setMeioPagamento(NFMeioPagamento.valueOfCodigo(method.getSefazCode()));
		if (method == InvoicePaymentMethod.OTHER) {
			detail.setDescricaoMeioPagamento("Outros");
		}
		detail.setValorPagamento(draft.invoiceTotal());
		NFNotaInfoPagamento payment = new NFNotaInfoPagamento();
		payment.setDetalhamentoFormasPagamento(Collections.singletonList(detail));
		return payment;
	}

	/**
	 * Converte um endereço do domínio em endereço da NF-e.
	 *
	 * @param source endereço do domínio
	 * @param phone  telefone (opcional)
	 * @return endereço da biblioteca
	 */
	private static NFEndereco toAddress(InvoiceAddress source, String phone) {
		NFEndereco address = new NFEndereco();
		address.setLogradouro(limit(source.street(), 60));
		address.setNumero(limit(source.streetNumber(), 60));
		if (source.complement() != null && !source.complement().isBlank()) {
			address.setComplemento(limit(source.complement(), 60));
		}
		address.setBairro(limit(source.district(), 60));
		address.setCodigoMunicipio(FiscalDataValidator.digitsOnly(source.cityIbgeCode()));
		address.setDescricaoMunicipio(limit(source.cityName(), 60));
		address.setUf(DFUnidadeFederativa.valueOfCodigo(source.stateCode().trim().toUpperCase(Locale.ROOT)));
		address.setCep(FiscalDataValidator.digitsOnly(source.zipCode()));
		address.setCodigoPais("1058");
		address.setDescricaoPais("BRASIL");
		String phoneDigits = FiscalDataValidator.digitsOnly(phone);
		if (phoneDigits.startsWith("55") && phoneDigits.length() > 11) {
			phoneDigits = phoneDigits.substring(2);
		}
		if (phoneDigits.length() >= 6 && phoneDigits.length() <= 14) {
			address.setTelefone(phoneDigits);
		}
		return address;
	}

	/**
	 * Rateia um valor entre os itens proporcionalmente ao valor bruto; o último
	 * item recebe a diferença de arredondamento para que a soma feche exatamente.
	 *
	 * @param amount      valor total a ratear
	 * @param grossValues valores brutos dos itens
	 * @return parcela de cada item
	 */
	static List<BigDecimal> prorate(BigDecimal amount, List<BigDecimal> grossValues) {
		List<BigDecimal> shares = new ArrayList<>();
		BigDecimal grossTotal = grossValues.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		if (amount.signum() == 0 || grossTotal.signum() == 0) {
			grossValues.forEach(value -> shares.add(BigDecimal.ZERO.setScale(2)));
			return shares;
		}
		BigDecimal distributed = BigDecimal.ZERO;
		for (int index = 0; index < grossValues.size(); index++) {
			BigDecimal share;
			if (index == grossValues.size() - 1) {
				share = amount.subtract(distributed);
			} else {
				share = amount.multiply(grossValues.get(index)).divide(grossTotal, 2, RoundingMode.HALF_UP);
			}
			distributed = distributed.add(share);
			shares.add(share.setScale(2, RoundingMode.HALF_UP));
		}
		return shares;
	}

	/**
	 * Normaliza o GTIN: aceita 8, 12, 13 ou 14 dígitos; caso contrário usa "SEM
	 * GTIN".
	 *
	 * @param gtin código informado
	 * @return GTIN válido ou "SEM GTIN"
	 */
	static String normalizeGtin(String gtin) {
		String digits = FiscalDataValidator.digitsOnly(gtin);
		return digits.matches("\\d{8}|\\d{12,14}") ? digits : NO_GTIN;
	}

	/**
	 * Junta as informações complementares padrão e as da venda.
	 *
	 * @param defaultInfo informação padrão da configuração
	 * @param saleInfo    informação da venda
	 * @return texto combinado (até 2000 caracteres) ou nulo
	 */
	private static String joinAdditionalInfo(String defaultInfo, String saleInfo) {
		StringBuilder builder = new StringBuilder();
		if (defaultInfo != null && !defaultInfo.isBlank()) {
			builder.append(defaultInfo.trim());
		}
		if (saleInfo != null && !saleInfo.isBlank()) {
			if (builder.length() > 0) {
				builder.append(" | ");
			}
			builder.append(saleInfo.trim());
		}
		return builder.length() == 0 ? null : limit(builder.toString(), 2000);
	}

	/**
	 * Converte o instante para o fuso de São Paulo, sem frações de segundo.
	 *
	 * @param issuedAt instante de emissão
	 * @return data/hora com fuso
	 */
	private static ZonedDateTime toZoned(OffsetDateTime issuedAt) {
		return issuedAt.atZoneSameInstant(SAO_PAULO).withNano(0);
	}

	/**
	 * Remove espaços extras e limita o tamanho do texto ao leiaute.
	 *
	 * @param value     texto
	 * @param maxLength tamanho máximo
	 * @return texto ajustado
	 */
	private static String limit(String value, int maxLength) {
		if (value == null) {
			return null;
		}
		String normalized = value.trim().replaceAll("\\s+", " ");
		return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength).trim();
	}
}
