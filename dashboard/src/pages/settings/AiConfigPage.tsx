import React, { useState, useEffect, useCallback } from 'react';
import { Save, AlertCircle } from 'lucide-react';
import { api } from '../../api/axios';

interface AiConfigFormData {
    nomeIa: string;
    prePrompt: string;
}

export function AiConfigPage() {
    const [isLoading, setIsLoading] = useState(false);
    const [successMsg, setSuccessMsg] = useState('');
    const [errorMsg, setErrorMsg] = useState('');

    const [formData, setFormData] = useState<AiConfigFormData>({
        nomeIa: 'Gemini',
        prePrompt: 'Gere um título otimizado e uma descrição atrativa para o seguinte produto. Retorne apenas JSON com as chaves "title" e "description".'
    });



    const loadConfig = useCallback(async () => {
        try {
            setIsLoading(true);
            const { data } = await api.get('/configs/ai');
            const geminiConfig = Array.isArray(data) ? data.find((config: { nomeIa?: string }) => config.nomeIa === 'Gemini') : undefined;

            if (geminiConfig) {
                setFormData(prev => ({
                    ...prev,
                    nomeIa: geminiConfig.nomeIa,
                    prePrompt: geminiConfig.prePrompt || prev.prePrompt
                }));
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

    const handleChange = (event: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
        const { name, value } = event.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (event: React.FormEvent) => {
        event.preventDefault();
        setSuccessMsg('');
        setErrorMsg('');
        setIsLoading(true);

        try {
            await api.post('/configs/ai', formData);
            setSuccessMsg('Configurações salvas com sucesso!');
        } catch (exception: unknown) {
            const errorTyped = exception as { response?: { data?: { detail?: string; message?: string } } };
            console.error('Erro ao salvar configuração de IA:', errorTyped);
            setErrorMsg(errorTyped.response?.data?.detail || errorTyped.response?.data?.message || 'Erro ao salvar configuração.');
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="space-y-6">
            <div className="flex justify-between items-center">
                <div>
                    <h1 className="text-2xl font-bold text-gray-900">Inteligência Artificial</h1>
                    <p className="mt-1 text-sm text-gray-500">
                        Configure as chaves e prompts para geração automática de conteúdo.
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
                            <label className="block text-sm font-medium text-gray-700 mb-1">
                                Nome da IA
                            </label>
                            <input
                                type="text"
                                name="nomeIa"
                                value={formData.nomeIa}
                                disabled
                                className="w-full px-4 py-2 bg-gray-50 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none transition-all text-gray-500"
                            />
                            <p className="mt-1 text-xs text-gray-500">
                                O sistema utiliza a integração com o Google Gemini.
                            </p>
                        </div>


                        <div className="md:col-span-2">
                            <label className="block text-sm font-medium text-gray-700 mb-1">
                                Pre-prompt Baseline
                            </label>
                            <textarea
                                name="prePrompt"
                                rows={4}
                                value={formData.prePrompt}
                                onChange={handleChange}
                                className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none transition-all"
                                placeholder="Ex: Gere um título e uma descrição atrativa para..."
                            />
                            <p className="mt-1 text-xs text-gray-500">
                                Instruções básicas enviadas para a IA antes de enviar o título e a imagem do produto.
                                Importante manter a instrução de retorno em JSON.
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
