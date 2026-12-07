import React, { useState, useEffect, useCallback } from 'react';
import { Save, AlertCircle, CheckCircle2 } from 'lucide-react';
import { api } from '../../api/axios';
import { CompanyService } from '../../services/CompanyService';

interface AiConfigFormData {
    nomeIa: string;
    prePrompt: string;
    provider: string;
    projectId: string;
    location: string;
    model: string;
    serviceAccountJson: string;
    blogPrePrompt: string;
    coverPrePrompt: string;
    imageModel: string;
}

/** Nome usado nos prompts padrão enquanto o cadastro da empresa não tem nome. */
const DEFAULT_STORE_NAME = 'Ateliê Filhos de Aruanda';

/**
 * Monta os prompts padrão de blog e capa com o nome da loja.
 *
 * @param storeName nome da loja
 * @returns prompts padrão de blog e de capa
 */
const buildDefaultPrompts = (storeName: string): Pick<AiConfigFormData, 'blogPrePrompt' | 'coverPrePrompt'> => ({
    blogPrePrompt: `Você é um redator do ${storeName}, especializado em Umbanda e Candomblé. A partir do título, escreva um título otimizado (SEO) e um artigo completo, com tom respeitoso e acolhedor. Retorne apenas JSON com as chaves "title" e "content".`,
    coverPrePrompt: `Crie uma imagem de capa elegante e respeitosa para um artigo de blog do ${storeName} (Umbanda e Candomblé), sem texto sobreposto.`
});

/**
 * Lê o nome da loja no cadastro da empresa (nome fantasia, depois razão social).
 *
 * @returns nome cadastrado ou o nome padrão quando vazio ou indisponível
 */
const loadStoreName = async (): Promise<string> => {
    try {
        const profile = await CompanyService.getProfile();
        return profile.tradeName?.trim() || profile.legalName?.trim() || DEFAULT_STORE_NAME;
    } catch {
        return DEFAULT_STORE_NAME;
    }
};

export function AiConfigPage() {
    const [isLoading, setIsLoading] = useState(false);
    const [successMsg, setSuccessMsg] = useState('');
    const [errorMsg, setErrorMsg] = useState('');
    // O segredo nunca volta do backend; só sabemos se já existe um configurado.
    const [serviceAccountConfigured, setServiceAccountConfigured] = useState(false);

    const [formData, setFormData] = useState<AiConfigFormData>({
        nomeIa: 'Gemini',
        prePrompt: 'Gere um título otimizado e uma descrição atrativa para o seguinte produto. Retorne apenas JSON com as chaves "title" e "description".',
        provider: 'vertex',
        projectId: '',
        location: 'us-central1',
        model: 'gemini-1.5-flash-002',
        serviceAccountJson: '',
        ...buildDefaultPrompts(DEFAULT_STORE_NAME),
        imageModel: 'imagen-3.0-generate-002'
    });

    const loadConfig = useCallback(async () => {
        try {
            setIsLoading(true);
            const storeDefaults = buildDefaultPrompts(await loadStoreName());
            setFormData(prev => ({ ...prev, ...storeDefaults }));
            const { data } = await api.get('/configs/ai');
            const geminiConfig = Array.isArray(data) ? data.find((config: { nomeIa?: string }) => config.nomeIa === 'Gemini') : undefined;

            if (geminiConfig) {
                setFormData(prev => ({
                    ...prev,
                    nomeIa: geminiConfig.nomeIa,
                    prePrompt: geminiConfig.prePrompt || prev.prePrompt,
                    provider: geminiConfig.provider || prev.provider,
                    projectId: geminiConfig.projectId || prev.projectId,
                    location: geminiConfig.location || prev.location,
                    model: geminiConfig.model || prev.model,
                    blogPrePrompt: geminiConfig.blogPrePrompt || prev.blogPrePrompt,
                    coverPrePrompt: geminiConfig.coverPrePrompt || prev.coverPrePrompt,
                    imageModel: geminiConfig.imageModel || prev.imageModel,
                    // Nunca carrega o segredo de volta.
                    serviceAccountJson: ''
                }));
                setServiceAccountConfigured(!!geminiConfig.serviceAccountConfigured);
            }
        } catch (error) {
            console.error('Erro ao carregar configurações de IA:', error);
        } finally {
            setIsLoading(false);
        }
    }, []);

    useEffect(() => {
        loadConfig();
    }, [loadConfig]);

    const handleChange = (event: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        const { name, value } = event.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (event: React.FormEvent) => {
        event.preventDefault();
        setSuccessMsg('');
        setErrorMsg('');
        setIsLoading(true);

        try {
            // serviceAccountJson em branco → backend preserva o que já está salvo (rotação parcial).
            await api.post('/configs/ai', formData);
            setSuccessMsg('Configurações salvas com sucesso!');
            if (formData.serviceAccountJson.trim()) {
                setServiceAccountConfigured(true);
                setFormData(prev => ({ ...prev, serviceAccountJson: '' }));
            }
        } catch (exception: unknown) {
            const errorTyped = exception as { response?: { data?: { detail?: string; message?: string } } };
            console.error('Erro ao salvar configuração de IA:', errorTyped);
            setErrorMsg(errorTyped.response?.data?.detail || errorTyped.response?.data?.message || 'Erro ao salvar configuração.');
        } finally {
            setIsLoading(false);
        }
    };

    const inputClass = 'w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none transition-all';

    return (
        <div className="space-y-6">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h1 className="text-2xl font-bold text-gray-900">Inteligência Artificial</h1>
                    <p className="mt-1 text-sm text-gray-500">
                        Configure o provedor (Vertex AI), o prompt de geração e as credenciais.
                    </p>
                </div>
            </div>

            <div className="bg-white rounded-lg shadow-sm border border-gray-200">
                <form onSubmit={handleSubmit} className="p-6 space-y-6">

                    {successMsg && (
                        <div className="p-4 bg-green-50 border border-green-200 rounded-md flex items-start">
                            <div className="ml-3 flex-1">
                                <p className="text-sm text-green-700">{successMsg}</p>
                            </div>
                        </div>
                    )}

                    {errorMsg && (
                        <div className="p-4 bg-red-50 border border-red-200 rounded-md flex items-start">
                            <AlertCircle className="w-5 h-5 text-red-500 mt-0.5" />
                            <div className="ml-3 flex-1">
                                <h3 className="text-sm font-medium text-red-800">Erro</h3>
                                <p className="text-sm text-red-700 mt-1">{errorMsg}</p>
                            </div>
                        </div>
                    )}

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        <div>
                            <label className="block text-sm font-medium text-gray-700 mb-1">Provedor</label>
                            <select name="provider" value={formData.provider} onChange={handleChange} className={inputClass}>
                                <option value="vertex">Google Vertex AI</option>
                                <option value="aistudio">Google AI Studio (API key)</option>
                            </select>
                        </div>

                        <div>
                            <label className="block text-sm font-medium text-gray-700 mb-1">Modelo</label>
                            <input type="text" name="model" value={formData.model} onChange={handleChange}
                                className={inputClass} placeholder="gemini-1.5-flash-002" />
                        </div>

                        <div>
                            <label className="block text-sm font-medium text-gray-700 mb-1">Projeto (GCP)</label>
                            <input type="text" name="projectId" value={formData.projectId} onChange={handleChange}
                                className={inputClass} placeholder="meu-projeto-gcp" />
                        </div>

                        <div>
                            <label className="block text-sm font-medium text-gray-700 mb-1">Região</label>
                            <input type="text" name="location" value={formData.location} onChange={handleChange}
                                className={inputClass} placeholder="us-central1" />
                        </div>

                        <div>
                            <label className="block text-sm font-medium text-gray-700 mb-1">Modelo de imagem (Imagen)</label>
                            <input type="text" name="imageModel" value={formData.imageModel} onChange={handleChange}
                                className={inputClass} placeholder="imagen-3.0-generate-002" />
                            <p className="mt-1 text-xs text-gray-500">Usado para gerar a capa dos artigos do blog.</p>
                        </div>

                        <div className="md:col-span-2">
                            <label className="block text-sm font-medium text-gray-700 mb-1 flex items-center gap-2">
                                Service Account (JSON)
                                {serviceAccountConfigured && (
                                    <span className="inline-flex items-center gap-1 text-xs text-green-600">
                                        <CheckCircle2 size={14} /> configurado
                                    </span>
                                )}
                            </label>
                            <textarea
                                name="serviceAccountJson"
                                rows={4}
                                value={formData.serviceAccountJson}
                                onChange={handleChange}
                                className={`${inputClass} font-mono text-xs`}
                                placeholder={serviceAccountConfigured
                                    ? 'Já configurado. Cole um novo JSON apenas para rotacionar a credencial.'
                                    : 'Cole aqui o JSON do Service Account do Google Cloud.'}
                            />
                            <p className="mt-1 text-xs text-gray-500">
                                Guardado criptografado no banco; nunca é exibido de volta. Para a rotação a cada 30 dias,
                                cole o novo JSON e salve — entra em vigor sem reiniciar o sistema.
                            </p>
                        </div>

                        <div className="md:col-span-2">
                            <label className="block text-sm font-medium text-gray-700 mb-1">
                                Prompt de geração do PRODUTO (modelo + regras)
                            </label>
                            <textarea
                                name="prePrompt"
                                rows={6}
                                value={formData.prePrompt}
                                onChange={handleChange}
                                className={inputClass}
                                placeholder="Ex: Você é o copywriter do Ateliê... siga este modelo de título e descrição..."
                            />
                            <p className="mt-1 text-xs text-gray-500">
                                Enviado junto com a imagem de capa, o título e a descrição do produto. Descreva aqui o modelo padrão,
                                as regras e 1–2 exemplos (few-shot). A saída em JSON {'{title, description}'} é garantida pelo backend.
                            </p>
                        </div>

                        <div className="md:col-span-2">
                            <label className="block text-sm font-medium text-gray-700 mb-1">
                                Prompt de geração do ARTIGO DE BLOG (modelo + regras)
                            </label>
                            <textarea
                                name="blogPrePrompt"
                                rows={6}
                                value={formData.blogPrePrompt}
                                onChange={handleChange}
                                className={inputClass}
                                placeholder="Ex: Você é o redator do Ateliê... siga este modelo de título e artigo..."
                            />
                            <p className="mt-1 text-xs text-gray-500">
                                Usado pelo botão "Gerar via IA" do artigo, a partir do título. A saída em JSON {'{title, content}'} é garantida pelo backend.
                            </p>
                        </div>

                        <div className="md:col-span-2">
                            <label className="block text-sm font-medium text-gray-700 mb-1">
                                Prompt de geração da CAPA do artigo (estilo da imagem)
                            </label>
                            <textarea
                                name="coverPrePrompt"
                                rows={4}
                                value={formData.coverPrePrompt}
                                onChange={handleChange}
                                className={inputClass}
                                placeholder="Ex: Imagem elegante e respeitosa, sem texto sobreposto..."
                            />
                            <p className="mt-1 text-xs text-gray-500">
                                Usado pelo botão "Gerar capa via IA" (Imagen), combinado com o título do artigo.
                            </p>
                        </div>
                    </div>

                    <div className="flex justify-end pt-4 border-t border-gray-100">
                        <button
                            type="submit"
                            disabled={isLoading}
                            className="px-6 py-2 bg-indigo-600 text-white font-medium rounded-lg hover:bg-indigo-700 focus:ring-4 focus:ring-indigo-100 transition-colors flex items-center gap-2 disabled:bg-indigo-400"
                        >
                            <Save size={20} />
                            {isLoading ? 'Salvando...' : 'Salvar Configurações'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
}
