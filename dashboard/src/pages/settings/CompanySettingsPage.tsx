import { useCallback, useEffect, useState } from 'react';
import { AlertTriangle, Building2, Download, Loader2, Save } from 'lucide-react';
import Button from '../../components/ui/Button';
import { FiscalFormField, FISCAL_INPUT_CLASSES } from '../../components/fiscal/FiscalFormField';
import { CompanyService } from '../../services/CompanyService';
import { OrderService } from '../../services/OrderService';
import { fiscalErrorMessage } from '../../services/FiscalService';
import { useToast } from '../../context/ToastContext';
import { lookupZipCode } from '../../utils/zipCode';
import { digitsOnly, STATE_CODES } from '../../utils/fiscalFormat';
import type { CompanyAddress, CompanyProfile } from '../../types/company';

type TextField = Exclude<keyof CompanyProfile, 'address' | 'updatedAt'>;

interface MelhorEnvioUser {
  firstname?: string;
  lastname?: string;
  email?: string;
  phone?: { area_code?: string; number?: string };
  document?: string;
  company_document?: string;
  state_register?: string;
}

/**
 * Lê um texto de um objeto vindo da API externa.
 *
 * @param source objeto
 * @param fieldKey chave
 * @returns texto (vazio quando ausente)
 */
const readText = (source: Record<string, unknown> | undefined, fieldKey: string): string => {
  const value = source?.[fieldKey];
  if (typeof value === 'string') return value;
  if (value && typeof value === 'object') {
    const nested = value as Record<string, unknown>;
    return String(nested.name ?? nested.city ?? '');
  }
  return value == null ? '' : String(value);
};

/**
 * Devolve o valor atual quando preenchido; senão o importado.
 *
 * @param current valor atual
 * @param imported valor importado
 * @returns valor resultante
 */
const keepOrFill = (current: string | null, imported: string): string | null =>
  current && current.trim() ? current : imported.trim() || current;

/**
 * Tela única com os dados da empresa (identidade, endereço, contato e presença online).
 * Frete, nota fiscal, e-mails e loja usam estes dados: preencha uma vez.
 *
 * @returns página de cadastro da empresa
 */
export function CompanySettingsPage() {
  const { addToast } = useToast();
  const [form, setForm] = useState<CompanyProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState('');
  const [importing, setImporting] = useState(false);
  const [lookingUpZip, setLookingUpZip] = useState(false);

  const loadProfile = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      setForm(await CompanyService.getProfile());
    } catch (error) {
      setLoadError(fiscalErrorMessage(error, 'Não foi possível carregar os dados da empresa.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProfile();
  }, [loadProfile]);

  const updateField = (field: TextField, value: string) =>
    setForm((previous) => (previous ? { ...previous, [field]: value } : previous));

  const updateAddress = (field: keyof CompanyAddress, value: string) =>
    setForm((previous) => (previous ? { ...previous, address: { ...previous.address, [field]: value } } : previous));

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

  const handleImport = async () => {
    setImporting(true);
    try {
      const info = await OrderService.getSellerInfo();
      const user = info.user as MelhorEnvioUser;
      const firstAddress = info.addresses?.[0];
      const fullName = [user.firstname, user.lastname].filter(Boolean).join(' ');
      const phone = user.phone?.area_code && user.phone?.number ? `${user.phone.area_code}${user.phone.number}` : '';
      const stateRegistration = (user.state_register ?? '').toUpperCase() === 'ISENTO' ? '' : user.state_register ?? '';
      setForm((previous) =>
        previous
          ? {
              ...previous,
              legalName: keepOrFill(previous.legalName, fullName),
              companyDocument: keepOrFill(previous.companyDocument, user.company_document ?? ''),
              stateRegistration: keepOrFill(previous.stateRegistration, stateRegistration),
              ownerDocument: keepOrFill(previous.ownerDocument, user.document ?? ''),
              contactEmail: keepOrFill(previous.contactEmail, user.email ?? ''),
              phone: keepOrFill(previous.phone, phone),
              address: {
                ...previous.address,
                street: keepOrFill(previous.address.street, readText(firstAddress, 'address')),
                streetNumber: keepOrFill(previous.address.streetNumber, readText(firstAddress, 'number')),
                complement: keepOrFill(previous.address.complement, readText(firstAddress, 'complement')),
                district: keepOrFill(previous.address.district, readText(firstAddress, 'district')),
                cityName: keepOrFill(previous.address.cityName, readText(firstAddress, 'city')),
                stateCode: keepOrFill(previous.address.stateCode, readText(firstAddress, 'state_abbr')),
                zipCode: keepOrFill(previous.address.zipCode, readText(firstAddress, 'postal_code'))
              }
            }
          : previous
      );
      addToast('Campos vazios preenchidos com a conta Melhor Envio. Revise e salve.', 'success');
    } catch {
      addToast('Não foi possível ler a conta Melhor Envio. Preencha manualmente.', 'error');
    } finally {
      setImporting(false);
    }
  };

  const handleSave = async () => {
    if (!form) return;
    setSaving(true);
    setSaveError('');
    try {
      setForm(await CompanyService.updateProfile(form));
      addToast('Dados da empresa salvos. Frete, nota fiscal, e-mails e loja já usam a nova versão.', 'success');
    } catch (error) {
      setSaveError(fiscalErrorMessage(error, 'Não foi possível salvar. Confira os dados e tente novamente.'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center gap-2 py-24 text-gray-600" aria-busy="true">
        <Loader2 className="h-5 w-5 animate-spin" aria-hidden="true" />
        Carregando dados da empresa...
      </div>
    );
  }

  if (loadError || !form) {
    return (
      <div role="alert" className="mx-auto max-w-xl space-y-3 rounded-xl border border-red-200 bg-red-50 p-4 text-red-800">
        <p className="flex items-start gap-2">
          <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
          {loadError || 'Dados indisponíveis.'}
        </p>
        <Button type="button" variant="secondary" className="min-h-[44px]" onClick={loadProfile}>
          Tentar novamente
        </Button>
      </div>
    );
  }

  const sectionClasses = 'rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-6';

  return (
    <div className="mx-auto max-w-4xl space-y-6 px-0 pb-24 sm:px-2">
      <header className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div className="space-y-1">
          <h1 className="flex items-center gap-2 text-2xl font-extrabold text-gray-900 sm:text-3xl">
            <Building2 className="h-7 w-7 text-indigo-600" aria-hidden="true" />
            Empresa
          </h1>
          <p className="text-sm text-gray-600">
            Preencha uma vez. Frete, nota fiscal, e-mails, rodapé da loja e buscadores usam estes dados.
          </p>
        </div>
        <Button type="button" variant="secondary" className="min-h-[44px] w-full sm:w-auto" isLoading={importing} aria-busy={importing} onClick={handleImport}>
          <Download className="h-4 w-4" aria-hidden="true" />
          Importar da conta Melhor Envio
        </Button>
      </header>

      <form
        className="space-y-6"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          handleSave();
        }}
      >
        <section className={sectionClasses} aria-labelledby="company-identity-title">
          <h2 id="company-identity-title" className="text-lg font-bold text-gray-900">
            Identidade
          </h2>
          <p className="mt-1 text-sm text-gray-600">Confira com o cartão CNPJ. A razão social sai na nota fiscal e na etiqueta.</p>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-6">
            <FiscalFormField id="company-legal-name" label="Razão social" className="sm:col-span-6">
              <input className={FISCAL_INPUT_CLASSES} value={form.legalName ?? ''} maxLength={60} autoComplete="organization" onChange={(event) => updateField('legalName', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-trade-name" label="Nome da loja" hint="Nome exibido aos clientes (rodapé, e-mails, buscadores)." className="sm:col-span-6">
              <input className={FISCAL_INPUT_CLASSES} value={form.tradeName ?? ''} maxLength={60} onChange={(event) => updateField('tradeName', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-document" label="CNPJ" className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.companyDocument ?? ''} inputMode="numeric" maxLength={18} onChange={(event) => updateField('companyDocument', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-state-registration" label="Inscrição estadual" hint="Somente números. Deixe vazio se for isento." className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.stateRegistration ?? ''} inputMode="numeric" maxLength={20} onChange={(event) => updateField('stateRegistration', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-owner-document" label="CPF do responsável (opcional)" hint="Usado pelo frete quando a conta é de pessoa física. Não aparece na loja." className="sm:col-span-6">
              <input className={FISCAL_INPUT_CLASSES} value={form.ownerDocument ?? ''} inputMode="numeric" maxLength={14} onChange={(event) => updateField('ownerDocument', event.target.value)} />
            </FiscalFormField>
          </div>
        </section>

        <section className={sectionClasses} aria-labelledby="company-address-title">
          <h2 id="company-address-title" className="text-lg font-bold text-gray-900">
            Endereço
          </h2>
          <p className="mt-1 text-sm text-gray-600">Origem dos envios e endereço do emitente da nota. Na loja só aparecem cidade e UF.</p>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-6">
            <FiscalFormField
              id="company-zip-code"
              label="CEP"
              hint={lookingUpZip ? 'Buscando endereço...' : 'Ao sair do campo, preenchemos rua, bairro, cidade e UF.'}
              className="sm:col-span-2"
            >
              <input className={FISCAL_INPUT_CLASSES} value={form.address.zipCode ?? ''} inputMode="numeric" maxLength={9} autoComplete="postal-code" onChange={(event) => updateAddress('zipCode', event.target.value)} onBlur={handleZipBlur} />
            </FiscalFormField>
            <FiscalFormField id="company-street" label="Rua" className="sm:col-span-4">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.street ?? ''} maxLength={60} autoComplete="address-line1" onChange={(event) => updateAddress('street', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-street-number" label="Número" className="sm:col-span-2">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.streetNumber ?? ''} maxLength={60} onChange={(event) => updateAddress('streetNumber', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-complement" label="Complemento (opcional)" className="sm:col-span-4">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.complement ?? ''} maxLength={60} autoComplete="address-line2" onChange={(event) => updateAddress('complement', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-district" label="Bairro" className="sm:col-span-2">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.district ?? ''} maxLength={60} onChange={(event) => updateAddress('district', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-city" label="Cidade" hint={form.address.cityIbgeCode ? `Código IBGE ${form.address.cityIbgeCode}` : undefined} className="sm:col-span-3">
              <input className={FISCAL_INPUT_CLASSES} value={form.address.cityName ?? ''} maxLength={60} autoComplete="address-level2" onChange={(event) => updateAddress('cityName', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-state" label="UF" className="sm:col-span-1">
              <select className={FISCAL_INPUT_CLASSES} value={(form.address.stateCode ?? '').toUpperCase()} onChange={(event) => updateAddress('stateCode', event.target.value)}>
                <option value="">—</option>
                {STATE_CODES.map((stateCode) => (
                  <option key={stateCode} value={stateCode}>
                    {stateCode}
                  </option>
                ))}
              </select>
            </FiscalFormField>
          </div>
        </section>

        <section className={sectionClasses} aria-labelledby="company-contact-title">
          <h2 id="company-contact-title" className="text-lg font-bold text-gray-900">
            Contato
          </h2>
          <p className="mt-1 text-sm text-gray-600">Exibidos aos clientes no rodapé, na página de contato e nos e-mails.</p>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-6">
            <FiscalFormField id="company-email" label="E-mail de contato" className="sm:col-span-6">
              <input type="email" className={FISCAL_INPUT_CLASSES} value={form.contactEmail ?? ''} maxLength={120} autoComplete="email" onChange={(event) => updateField('contactEmail', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-phone" label="Telefone" hint="Com DDD." className="sm:col-span-3">
              <input type="tel" className={FISCAL_INPUT_CLASSES} value={form.phone ?? ''} maxLength={20} autoComplete="tel" onChange={(event) => updateField('phone', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-whatsapp" label="WhatsApp" hint="Com DDD." className="sm:col-span-3">
              <input type="tel" className={FISCAL_INPUT_CLASSES} value={form.whatsapp ?? ''} maxLength={20} onChange={(event) => updateField('whatsapp', event.target.value)} />
            </FiscalFormField>
          </div>
        </section>

        <section className={sectionClasses} aria-labelledby="company-online-title">
          <h2 id="company-online-title" className="text-lg font-bold text-gray-900">
            Presença online
          </h2>
          <p className="mt-1 text-sm text-gray-600">Endereços completos, começando com https://</p>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-6">
            <FiscalFormField id="company-site" label="Site da loja" className="sm:col-span-6">
              <input type="url" className={FISCAL_INPUT_CLASSES} value={form.siteUrl ?? ''} maxLength={255} autoComplete="url" onChange={(event) => updateField('siteUrl', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-logo" label="Logo (endereço da imagem)" className="sm:col-span-6">
              <input type="url" className={FISCAL_INPUT_CLASSES} value={form.logoUrl ?? ''} maxLength={500} onChange={(event) => updateField('logoUrl', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-instagram" label="Instagram" className="sm:col-span-3">
              <input type="url" className={FISCAL_INPUT_CLASSES} value={form.instagramUrl ?? ''} maxLength={255} onChange={(event) => updateField('instagramUrl', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-tiktok" label="TikTok" className="sm:col-span-3">
              <input type="url" className={FISCAL_INPUT_CLASSES} value={form.tiktokUrl ?? ''} maxLength={255} onChange={(event) => updateField('tiktokUrl', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-youtube" label="YouTube" className="sm:col-span-3">
              <input type="url" className={FISCAL_INPUT_CLASSES} value={form.youtubeUrl ?? ''} maxLength={255} onChange={(event) => updateField('youtubeUrl', event.target.value)} />
            </FiscalFormField>
            <FiscalFormField id="company-marketplace" label="Loja em marketplace" hint="Ex.: Mercado Livre." className="sm:col-span-3">
              <input type="url" className={FISCAL_INPUT_CLASSES} value={form.marketplaceUrl ?? ''} maxLength={255} onChange={(event) => updateField('marketplaceUrl', event.target.value)} />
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
            Salvar dados da empresa
          </Button>
        </div>
      </form>
    </div>
  );
}
