import { api } from '../api/axios';

interface ConfigResponse {
    key: string;
    value: string;
}

interface PageResponse<T> {
    content: T[];
    totalElements: number;
}

export interface StockPriority {
    label: string;
    maxLevel: number;
    color: string;
}

export interface StockAlertSettings {
    threshold: number;
    messageTemplate: string;
    priorities: StockPriority[];
}

const DEFAULT_SETTINGS: StockAlertSettings = {
    threshold: 10,
    messageTemplate: 'O produto {product} atingiu o estoque baixo de {stock} unidades.',
    priorities: [
        { label: 'Crítico', maxLevel: 5, color: 'red' },
        { label: 'Atenção', maxLevel: 15, color: 'amber' },
    ]
};

const CONFIG_KEY = 'inventory.alert_settings';

export const StockAlertService = {
    getSettings: async (): Promise<StockAlertSettings> => {
        try {
            const { data } = await api.get<PageResponse<ConfigResponse>>('/admin/configs', {
                params: { size: 1000 }
            });
            const configs = data.content || [];
            const config = configs.find((_config) => _config.key === CONFIG_KEY);

            if (config && config.value) {
                return JSON.parse(config.value);
            }

            return DEFAULT_SETTINGS;
        } catch (error) {
            console.error('Erro ao buscar configurações de alerta:', error);
            return DEFAULT_SETTINGS;
        }
    },

    saveSettings: async (settings: StockAlertSettings): Promise<void> => {
        await api.post('/admin/configs', {
            configKey: CONFIG_KEY,
            configValue: JSON.stringify(settings)
        });
    }
};
