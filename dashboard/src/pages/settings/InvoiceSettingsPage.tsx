import { useCallback, useEffect, useState } from 'react';
import { AlertTriangle, CheckCircle2, FileText, KeyRound, Loader2, Save, ShieldCheck, Upload } from 'lucide-react';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { FiscalFormField, FISCAL_INPUT_CLASSES } from '../../components/fiscal/FiscalFormField';
import { FiscalInvoiceList } from '../../components/fiscal/FiscalInvoiceList';
import { FiscalService, fiscalErrorMessage } from '../../services/FiscalService';
import { useToast } from '../../context/ToastContext';
import { lookupZipCode } from '../../utils/zipCode';
import { daysUntil, digitsOnly, ENVIRONMENT_LABELS, formatDateTime, formatDocument, STATE_CODES } from '../../utils/fiscalFormat';
import type { FiscalAddress, FiscalEnvironment, FiscalSettings, FiscalSettingsPayload } from '../../types/fiscal';

const EXPIRY_WARNING_DAYS = 30;

/**
 * Extrai os campos editáveis da configuração recebida.
 *
 * @param settings configuração da API
 * @returns formulário
 */
const toForm = (settings: FiscalSettings): FiscalSettingsPayload => ({
  automaticEmission: settings.automaticEmission,
  environment: settings.environment,
  invoiceSeries: settings.invoiceSeries,
  nextInvoiceNumber: settings.nextInvoiceNumber,
  legalName: settings.legalName,
  tradeName: settings.tradeName,
  companyDocument: settings.companyDocument,
  stateRegistration: settings.stateRegistration,
  address: settings.address ?? {
    street: null,
    streetNumber: null,
    complement: null,
    district: null,
    cityName: null,
    cityIbgeCode: null,
    stateCode: null,
    zipCode: null
  },
  phone: settings.phone,
  defaultNcm: settings.defaultNcm,
  operationNature: settings.operationNature,
  additionalInfo: settings.additionalInfo
});

/**
 * Tela de configuração da NF-e: emissão automática, ambiente, dados do emitente, padrões fiscais,
 * numeração, certificado digital A1 e a lista das notas emitidas.
 *
 * @returns página de configuração
 */
export function InvoiceSettingsPage() {
  const { addToast } = useToast();
  const [settings, setSettings] = useState<FiscalSettings | null>(null);
  const [form, setForm] = useState<FiscalSettingsPayload | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState('');
  const [productionConfirmOpen, setProductionConfirmOpen] = useState(false);
  const [certificateFile, setCertificateFile] = useState<File | null>(null);
  const [certificatePassword, setCertificatePassword] = useState('');
  const [certificateError, setCertificateError] = useState('');
  const [uploading, setUploading] = useState(false);
  const [lookingUpZip, setLookingUpZip] = useState(false);

  const applySettings = (loaded: FiscalSettings) => {
    setSettings(loaded);
    setForm(toForm(loaded));
  };

  const loadSettings = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      applySettings(await FiscalService.getSettings());
    } catch (error) {
      setLoadError(fiscalErrorMessage(error, 'Não foi possível carregar a configuração da nota fiscal.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSettings();
  }, [loadSettings]);

  const updateField = <K extends keyof FiscalSettingsPayload>(field: K, value: FiscalSettingsPayload[K]) =>
    setForm((previous) => (previous ? { ...previous, [field]: value } : previous));

  const updateAddress = (field: keyof FiscalAddress, value: string) =>
    setForm((previous) => (previous ? { ...previous, address: { ...previous.address, [field]: value } } : previous));

  const handleEnvironmentChange = (environment: FiscalEnvironment) => {
    if (environment === 'PRODUCTION' && form?.environment !== 'PRODUCTION') {
      setProductionConfirmOpen(true);
      return;
    }
    updateField('environment', environment);
  };

  const handleZipBlur = async () => {
    if (!form) return;
    const zipCode = digitsOnly(form.address.zipCode);
    if (zipCode.length !== 8) return;
    setLookingUpZip(true);
    const found = await lookupZipCode(zipCode);
    setLookingUpZip(false);
    if (!found) return;
    setForm((previous) =>
      previous
        ? {
            ...previous,
            address: {
              ...previous.address,
              zipCode,
              street: previous.address.street || found.street,
              district: previous.address.district || found.district,
              cityName: found.cityName,
              stateCode: found.stateCode,
              cityIbgeCode: found.cityIbgeCode
            }
          }
        : previous
    );
  };

  const handleSave = async () => {
    if (!form) return;
    setSaving(true);
    setSaveError('');
    try {
      applySettings(await FiscalService.updateSettings(form));
      addToast('Configuração da nota fiscal salva.', 'success');
    } catch (error) {
      setSaveError(fiscalErrorMessage(error, 'Não foi possível salvar. Confira os dados e tente novamente.'));
    } finally {
      setSaving(false);
    }
  };

  const handleUploadCertificate = async () => {
    if (!certificateFile) {
      setCertificateError('Selecione o arquivo do certificado (.pfx ou .p12).');
      return;
    }
    if (!certificatePassword) {
      setCertificateError('Informe a senha do certificado.');
      return;
    }
    setUploading(true);
    setCertificateError('');
    try {
      const updated = await FiscalService.uploadCertificate(certificateFile, certificatePassword);
      setSettings(updated);
      setCertificateFile(null);
      setCertificatePassword('');
      addToast('Certificado digital salvo com segurança.', 'success');
    } catch (error) {
      setCertificateError(fiscalErrorMessage(error, 'Não foi possível validar o certificado.'));
    } finally {
      setUploading(false);
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center gap-2 py-24 text-gray-600" aria-busy="true">
        <Loader2 className="h-5 w-5 animate-spin" aria-hidden="true" />
        Carregando configuração da nota fiscal...
      </div>
    );
  }

  if (loadError || !settings || !form) {
    return (
      <div role="alert" className="mx-auto max-w-xl space-y-3 rounded-xl border border-red-200 bg-red-50 p-4 text-red-800">
        <p className="flex items-start gap-2">
          <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
          {loadError || 'Configuração indisponível.'}
        </p>
        <Button type="button" variant="secondary" className="min-h-[44px]" onClick={loadSettings}>
          Tentar novamente
        </Button>
      </div>
    );
  }

  const certificateDays = daysUntil(settings.certificateExpiresAt);
  const certificateExpiringSoon = certificateDays !== null && certificateDays <= EXPIRY_WARNING_DAYS;

  return (
    <div className="mx-auto max-w-4xl space-y-6 px-0 pb-24 sm:px-2">
      <header className="space-y-1">
        <h1 className="flex items-center gap-2 text-2xl font-extrabold text-gray-900 sm:text-3xl">
          <FileText className="h-7 w-7 text-indigo-600" aria-hidden="true" />
          Nota Fiscal (NF-e)
        </h1>
        <p className="text-sm text-gray-600">
          Emissão de NF-e direto na Sefaz, com o certificado digital A1 da loja. Configure uma vez e emita automaticamente
          ou manualmente a partir dos pedidos e das vendas manuais.
        </p>
      </header>

      <section
        aria-live="polite"
        className={`rounded-xl border p-4 sm:p-6 ${settings.ready ? 'border-emerald-200 bg-emerald-50' : 'border-amber-200 bg-amber-50'}`}
      >
        <h2 className="flex items-center gap-2 text-lg font-bold text-gray-900">
          {settings.ready ? (
            <CheckCircle2 className="h-5 w-5 text-emerald-700" aria-hidden="true" />
          ) : (
            <AlertTriangle className="h-5 w-5 text-amber-700" aria-hidden="true" />
          )}
          {settings.ready ? 'Pronta para emitir' : 'Falta pouco para emitir'}
        </h2>
        <p className="mt-1 text-sm text-gray-800">
          Ambiente: <strong>{ENVIRONMENT_LABELS[settings.environment]}</strong> · Emissão automática:{' '}
          <strong>{settings.automaticEmission ? 'ligada' : 'desligada'}</strong>
        </p>
        {!settings.ready && (
          <ul className="mt-3 list-disc space-y-1 pl-6 text-sm text-amber-900">
            {settings.missing.map((item) => (
              <li key={item.field}>{item.message}</li>
            ))}
          </ul>
        )}
      </section>

      <form
        className="space-y-6"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          handleSave();
        }}
      >
        <section className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6" aria-labelledby="fiscal-automatic-title">
          <div className="flex items-start justify-between gap-4">
            <div>
              <h2 id="fiscal-automatic-title" className="text-lg font-bold text-gray-900">
                Emissão automática
              </h2>
              <p className="mt-1 text-sm text-gray-600">
                Ligada: a nota é emitida sozinha quando o pagamento do pedido é aprovado. Se faltar algum dado, a equipe
                recebe um alerta para emitir manualmente. Desligada: você emite pelo botão “Emitir nota fiscal” no pedido.
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={form.automaticEmission}
              aria-labelledby="fiscal-automatic-title"
              onClick={() => updateField('automaticEmission', !form.automaticEmission)}
              className={`relative inline-flex h-11 w-[4.5rem] shrink-0 items-center rounded-full p-1 transition-colors focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2 ${
                form.automaticEmission ? 'bg-indigo-600' : 'bg-gray-300'
              }`}
            >
              <span
                className={`inline-block h-9 w-9 rounded-full bg-white shadow transition-transform ${
                  form.automaticEmission ? 'translate-x-7' : 'translate-x-0'
                }`}
              />
              <span className="sr-only">{form.automaticEmission ? 'Ligada' : 'Desligada'}</span>
            </button>
          </div>
          {form.automaticEmission && !settings.ready && (
            <p className="mt-3 flex items-start gap-2 text-sm text-amber-800">
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              Enquanto houver pendências acima, as notas automáticas não serão emitidas e a equipe será avisada.
            </p>
          )}
        </section>

        <section className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6" aria-labelledby="fiscal-environment-title">
          <h2 id="fiscal-environment-title" className="text-lg font-bold text-gray-900">
            Ambiente
          </h2>
          <p className="mt-1 text-sm text-gray-600">
            Comece em homologação para testar: as notas saem sem valor fiscal. Passe para produção só depois que uma nota de
            teste for autorizada.
          </p>
          <fieldset className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2">
            <legend className="sr-only">Ambiente da Sefaz</legend>
            {(['HOMOLOGATION', 'PRODUCTION'] as FiscalEnvironment[]).map((environment) => (
              <label
                key={environment}
                className={`flex min-h-[44px] cursor-pointer items-center gap-3 rounded-lg border p-3 text-base ${
                  form.environment === environment ? 'border-indigo-500 bg-indigo-50 text-indigo-900' : 'border-gray-300 text-gray-800'
                }`}
              >
                <input
                  type="radio"
                  name="fiscal-environment"
                  className="h-5 w-5 text-indigo-600 focus:ring-indigo-500"
                  checked={form.environment === environment}
                  onChange={() => handleEnvironmentChange(environment)}
                />
                {ENVIRONMENT_LABELS[environment]}
              </label>
            ))}
          </fieldset>
        </section>

        <section className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6" aria-labelledby="fiscal-issuer-title">
          <h2 id="fiscal-issuer-title" className="text-lg font-bold text-gray-900">
            Dados da empresa (emitente)
          </h2>
          <p className="mt-1 text-sm text-gray-600">Pré-preenchidos com o remetente do frete. Confira com o cartão CNPJ.</p>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-6">
            <FiscalFormField id="fiscal-legal-name" label="Razão social" className="sm:col-span-6">
              <input className={FISCAL_INPUT_CLASSES} value={form.legalName ?? ''} maxLength={60} autoComplete="organization" onChange={(event) => updateField('legalName', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-trade-name" label="Nome fantasia (opcional)" className="sm:col-span-6">
              <input className={FISCAL_INPUT_CLASSES} value={form.tradeName ?? ''} maxLength={60} onChange={(event) => updateField('tradeName', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-company-document" label="CNPJ" className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.companyDocument ?? ''} inputMode="numeric" maxLength={18} onChange={(event) => updateField('companyDocument', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-state-registration" label="Inscrição estadual" hint="Somente números." className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.stateRegistration ?? ''} inputMode="numeric" maxLength={20} onChange={(event) => updateField('stateRegistration', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField
              id="fiscal-zip-code"
              label="CEP"
              hint={lookingUpZip ? 'Buscando endereço...' : 'Ao sair do campo, preenchemos cidade, UF e código do município.'}
              className="sm:col-span-2"
            >
              <input className={FISCAL_INPUT_CLASSES} value={form.address.zipCode ?? ''} inputMode="numeric" maxLength={9} autoComplete="postal-code" onChange={(event) => updateAddress('zipCode', event.target.value)} onBlur={handleZipBlur} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-street" label="Rua" className="sm:col-span-4">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.street ?? ''} maxLength={60} autoComplete="address-line1" onChange={(event) => updateAddress('street', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-street-number" label="Número" className="sm:col-span-2">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.streetNumber ?? ''} maxLength={60} onChange={(event) => updateAddress('streetNumber', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-complement" label="Complemento (opcional)" className="sm:col-span-4">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.complement ?? ''} maxLength={60} autoComplete="address-line2" onChange={(event) => updateAddress('complement', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-district" label="Bairro" className="sm:col-span-2">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.district ?? ''} maxLength={60} onChange={(event) => updateAddress('district', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-city" label="Cidade" hint={form.address.cityIbgeCode ? `Código IBGE ${form.address.cityIbgeCode}` : undefined} className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.cityName ?? ''} maxLength={60} autoComplete="address-level2" onChange={(event) => updateAddress('cityName', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-state" label="UF" className="sm:col-span-1">
              <select className={FISCAL_INPUT_CLASSES} value={(form.address.stateCode ?? '').toUpperCase()} onChange={(event) => updateAddress('stateCode', event.target.value)}>
                <option value="">—</option>
                {STATE_CODES.map((stateCode) => (
                  <option key={stateCode} value={stateCode}>
                    {stateCode}
                  </option>
                ))}
              </select>
            </FiscalFormField>
            <FiscalFormField id="fiscal-phone" label="Telefone (opcional)" className="sm:col-span-3">
              <input type="tel" className={FISCAL_INPUT_CLASSES} value={form.phone ?? ''} maxLength={20} autoComplete="tel" onChange={(event) => updateField('phone', event.target.value)} />
            </FiscalFormField>
          </div>
        </section>

        <section className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6" aria-labelledby="fiscal-defaults-title">
          <h2 id="fiscal-defaults-title" className="text-lg font-bold text-gray-900">
            Padrões da nota
          </h2>
          <p className="mt-1 text-sm text-gray-600">
            Empresa MEI: a nota sai com CRT 4, CSOSN 102 e CFOP 5102 (mesmo estado) ou 6102 (outro estado), conforme a
            NT 2024.001. Confirme o NCM dos produtos com seu contador.
          </p>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-6">
            <FiscalFormField id="fiscal-default-ncm" label="NCM padrão (opcional)" hint="Usado nos produtos que ainda não têm NCM. 8 dígitos." className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.defaultNcm ?? ''} inputMode="numeric" maxLength={10} onChange={(event) => updateField('defaultNcm', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-operation-nature" label="Natureza da operação" className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.operationNature ?? ''} maxLength={60} onChange={(event) => updateField('operationNature', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-series" label="Série" hint="Normalmente 1." className="sm:col-span-2">
              <input type="number" min={0} max={999} className={FISCAL_INPUT_CLASSES} value={form.invoiceSeries} onChange={(event) => updateField('invoiceSeries', Number(event.target.value))} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-next-number" label="Próximo número" hint="Se já emitiu notas em outro sistema, continue a numeração." className="sm:col-span-4">
              <input type="number" min={1} className={FISCAL_INPUT_CLASSES} value={form.nextInvoiceNumber} onChange={(event) => updateField('nextInvoiceNumber', Number(event.target.value))} />
            </FiscalFormField>
            <FiscalFormField id="fiscal-additional-info" label="Informações complementares (opcional)" hint="Aparece no rodapé do DANFE." className="sm:col-span-6">
              <textarea className={`${FISCAL_INPUT_CLASSES} min-h-[88px]`} value={form.additionalInfo ?? ''} maxLength={2000} onChange={(event) => updateField('additionalInfo', event.target.value)} />
            </FiscalFormField>
          </div>
        </section>

        {saveError && (
          <p role="alert" className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-800">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
            {saveError}
          </p>
        )}

        <div className="sticky bottom-0 z-10 -mx-4 border-t border-gray-200 bg-white/95 px-4 py-3 pb-[calc(0.75rem+env(safe-area-inset-bottom))] backdrop-blur sm:mx-0 sm:rounded-xl sm:border">
          <Button type="submit" className="min-h-[44px] w-full sm:w-auto" isLoading={saving} aria-busy={saving}>
            <Save className="h-4 w-4" aria-hidden="true" />
            Salvar configuração
          </Button>
        </div>
      </form>

      <section className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6" aria-labelledby="fiscal-certificate-title">
        <h2 id="fiscal-certificate-title" className="flex items-center gap-2 text-lg font-bold text-gray-900">
          <KeyRound className="h-5 w-5 text-indigo-600" aria-hidden="true" />
          Certificado digital A1
        </h2>
        {settings.certificateConfigured ? (
          <div
            className={`mt-3 rounded-lg border p-3 text-sm ${
              certificateExpiringSoon ? 'border-amber-200 bg-amber-50 text-amber-900' : 'border-emerald-200 bg-emerald-50 text-emerald-900'
            }`}
          >
            <p className="flex items-start gap-2 font-semibold">
              {certificateExpiringSoon ? (
                <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              ) : (
                <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              )}
              {certificateDays !== null && certificateDays < 0
                ? 'Certificado vencido'
                : certificateExpiringSoon
                  ? `Certificado vence em ${certificateDays} dia(s)`
                  : 'Certificado instalado'}
            </p>
            <p className="mt-1 break-words">Titular: {settings.certificateHolder ?? '—'}</p>
            <p>Validade: {formatDateTime(settings.certificateExpiresAt)}</p>
            {settings.companyDocument && <p>CNPJ do emitente: {formatDocument(settings.companyDocument)}</p>}
          </div>
        ) : (
          <p className="mt-2 text-sm text-gray-600">
            Envie o arquivo .pfx ou .p12 do e-CNPJ A1 e a senha. Ele fica guardado criptografado e nunca é exibido.
          </p>
        )}
        <form
          className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2"
          noValidate
          onSubmit={(event) => {
            event.preventDefault();
            handleUploadCertificate();
          }}
        >
          <FiscalFormField id="fiscal-certificate-file" label={settings.certificateConfigured ? 'Trocar certificado (.pfx/.p12)' : 'Arquivo do certificado (.pfx/.p12)'}>
            <input
              type="file"
              accept=".pfx,.p12,application/x-pkcs12"
              className={`${FISCAL_INPUT_CLASSES} file:mr-3 file:rounded-md file:border-0 file:bg-indigo-50 file:px-3 file:py-2 file:text-indigo-700`}
              onChange={(event) => setCertificateFile(event.target.files?.[0] ?? null)}
            />
          </FiscalFormField>
          <FiscalFormField id="fiscal-certificate-password" label="Senha do certificado">
            <input
              type="password"
              autoComplete="off"
              className={FISCAL_INPUT_CLASSES}
              value={certificatePassword}
              onChange={(event) => setCertificatePassword(event.target.value)}
            />
          </FiscalFormField>
          {certificateError && (
            <p role="alert" className="flex items-start gap-2 text-sm text-red-700 sm:col-span-2">
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              {certificateError}
            </p>
          )}
          <div className="sm:col-span-2">
            <Button type="submit" variant="secondary" className="min-h-[44px] w-full sm:w-auto" isLoading={uploading} aria-busy={uploading}>
              <Upload className="h-4 w-4" aria-hidden="true" />
              Enviar certificado
            </Button>
          </div>
        </form>
      </section>

      <FiscalInvoiceList />

      <BaseModal isOpen={productionConfirmOpen} onClose={() => setProductionConfirmOpen(false)} title="Passar para produção?">
        <div className="space-y-4">
          <p className="text-sm text-gray-700">
            Em produção as notas têm valor fiscal e só podem ser desfeitas por cancelamento dentro do prazo legal. Faça
            antes pelo menos uma nota de teste autorizada em homologação.
          </p>
          <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
            <Button type="button" variant="secondary" className="min-h-[44px]" onClick={() => setProductionConfirmOpen(false)}>
              Continuar em homologação
            </Button>
            <Button
              type="button"
              className="min-h-[44px]"
              onClick={() => {
                updateField('environment', 'PRODUCTION');
                setProductionConfirmOpen(false);
              }}
            >
              Usar produção
            </Button>
          </div>
        </div>
      </BaseModal>
    </div>
  );
}
