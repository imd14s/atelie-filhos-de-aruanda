import { api } from '../api/axios';

export interface UploadResponse {
    id: string;
    url: string;
}

export const MediaService = {
    upload: async (file: File, onProgress?: (progress: number) => void): Promise<UploadResponse> => {
        const formData = new FormData();
        formData.append('file', file);
        formData.append('public', 'true');

        const { data } = await api.post<UploadResponse>('/media', formData, {
            onUploadProgress: (progressEvent) => {
                if (onProgress && progressEvent.total) {
                    const progress = Math.round((progressEvent.loaded * 100) / progressEvent.total);
                    onProgress(progress);
                }
            }
        });
        return data;
    },

    /**
     * Deletes a media asset by id via DELETE /media/{id} (F4C). The backend
     * removes the file from storage and the DB row in the same transaction;
     * 404 if the id is unknown.
     */
    delete: async (mediaId: string): Promise<void> => {
        await api.delete(`/media/${mediaId}`);
    },

    /**
     * Promotes a media asset to cover via PATCH /media/{id}/cover (F4D). The
     * backend resets is_cover on sibling media of the same variant before
     * marking this one. Rejects videos with 422.
     */
    setAsCover: async (mediaId: string): Promise<UploadResponse> => {
        const { data } = await api.patch<UploadResponse>(`/media/${mediaId}/cover`);
        return data;
    },

    removeBackground: async (): Promise<string> => {
        throw new Error('COMING_SOON');
    },

    generateMockup: async (): Promise<string> => {
        throw new Error('COMING_SOON');
    }
};
