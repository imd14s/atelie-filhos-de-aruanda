import { api } from '../api/axios';

export interface SubscriptionPriceCalculateRequest {
  planId: string;
  frequency: string;
  selectedProducts?: Array<{ productId: string; quantity: number }>;
  cep?: string;
  shippingCost?: number;
  includeShippingInTotal?: boolean;
  adminPaysShipping?: boolean;
}

export interface SubscriptionPriceCalculateResponse {
  planId: string;
  planName: string;
  frequency: string;
  basePrice: number;
  productsPrice: number;
  subtotal: number;
  frequencyDiscountPercentage: number;
  frequencyDiscountAmount: number;
  subtotalWithDiscount: number;
  adminPaysShipping: boolean;
  shippingCost: number;
  includeShippingInTotal: boolean;
  finalPrice: number;
  isValid: boolean;
  validationMessage?: string;
  calculatedAt: string;
}

export interface SubscriptionPlanTemplate {
  id: string;
  planId: string;
  name: string;
  minProducts: number;
  maxProducts: number;
  basePrice: number;
  availableFrequencies: string[];
  preSelectedProductIds: string[];
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export const subscriptionService = {
getPlans: async () => {
const response = await api.get('/subscription-plans');
return response.data;
},

getActivePlans: async () => {
const response = await api.get('/subscription-plans/active');
return response.data;
},

getPlanById: async (id: string) => {
const response = await api.get(`/subscription-plans/${id}`);
return response.data;
},

createPlan: async (plan: Record<string, unknown>, imageFile?: File) => {
const formData = new FormData();
formData.append('plan', new Blob([JSON.stringify(plan)], { type: 'application/json' }));
if (imageFile) {
formData.append('image', imageFile);
}
const response = await api.post('/subscription-plans', formData, {
headers: { 'Content-Type': 'multipart/form-data' }
});
return response.data;
},

updatePlan: async (id: string, plan: Record<string, unknown>, imageFile?: File) => {
const formData = new FormData();
formData.append('plan', new Blob([JSON.stringify(plan)], { type: 'application/json' }));
if (imageFile) {
formData.append('image', imageFile);
}
const response = await api.put(`/subscription-plans/${id}`, formData, {
headers: { 'Content-Type': 'multipart/form-data' }
});
return response.data;
},

deletePlan: async (id: string) => {
await api.delete(`/subscription-plans/${id}`);
},

calculatePrice: async (id: string, request: SubscriptionPriceCalculateRequest): Promise<SubscriptionPriceCalculateResponse> => {
const response = await api.post<SubscriptionPriceCalculateResponse>(`/subscription-plans/${id}/calculate`, request);
return response.data;
},

getTemplates: async (planId: string) => {
const response = await api.get(`/subscription-plans/${planId}/templates`);
return response.data;
},

getTemplate: async (templateId: string) => {
const response = await api.get(`/subscription-plans/templates/${templateId}`);
return response.data;
},

createTemplate: async (planId: string, template: Record<string, unknown>) => {
const response = await api.post(`/subscription-plans/${planId}/templates`, template);
return response.data;
},

updateTemplate: async (templateId: string, template: Record<string, unknown>) => {
const response = await api.put(`/subscription-plans/templates/${templateId}`, template);
return response.data;
},

deleteTemplate: async (templateId: string) => {
await api.delete(`/subscription-plans/templates/${templateId}`);
}
};
