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

/**
 * Config Service
 * Handles system configuration operations via AdminConfigController API
 */
export const ConfigService = {
  /**
   * Fetches all system configurations
   * @returns Promise resolving to array of system configurations
   */
  getAll: async (): Promise<SystemConfig[]> => {
    const { data } = await api.get<BackendConfig>('/admin/configs');
    return (data.content || []).map((item: BackendConfig) => ({
      configKey: item.key || item.configKey || '',
      configValue: item.value || item.configValue || '',
      configJson: item.configJson
    }));
  },

  /**
   * Creates or updates a configuration
   * @param config - Configuration data to save
   * @returns Promise resolving when configuration is saved
   */
  upsert: async (config: CreateConfigDTO) => {
    return api.post('/admin/configs', config);
  },

  /**
   * Deletes a configuration by key
   * @param key - Configuration key to delete
   * @returns Promise resolving when deletion is complete
   */
  delete: async (key: string) => {
    return api.delete(`/admin/configs/${key}`);
  },

  /**
   * Gets a single configuration by key
   * @param key - Configuration key to search for
   * @returns Promise resolving to configuration or null if not found
   */
  get: async (key: string): Promise<SystemConfig | null> => {
    const configs = await ConfigService.getAll();
    return configs.find(item => item.configKey === key) || null;
  }
};
