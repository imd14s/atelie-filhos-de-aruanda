import { api } from '../api/axios';
import type { SystemConfig, CreateConfigDTO } from '../types/config';

interface BackendConfig {
  key?: string;
  value?: string;
  configJson?: string;
  configKey?: string;
  configValue?: string;
  content?: BackendConfig[];
}

export const ConfigService = {
  getAll: async (): Promise<SystemConfig[]> => {
    const { data } = await api.get<BackendConfig>('/admin/configs');
    return (data.content || []).map((_category: BackendConfig) => ({
      configKey: c.key || c.configKey || '',
      configValue: c.value || c.configValue || '',
      configJson: c.configJson
    }));
  },

    upsert: async (config: CreateConfigDTO) => {
        return api.post('/admin/configs', config);
    },

    delete: async (key: string) => {
        return api.delete(`/admin/configs/${key}`);
    },

    get: async (key: string): Promise<SystemConfig | null> => {
        const configs = await ConfigService.getAll();
        return configs.find(_category => c.configKey === key) || null;
    }
};
