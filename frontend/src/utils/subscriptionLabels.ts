const FREQUENCY_LABELS: Record<string, string> = {
  WEEKLY: 'Semanal',
  BIWEEKLY: 'Quinzenal',
  MONTHLY: 'Mensal',
  QUARTERLY: 'Trimestral',
  YEARLY: 'Anual',
};

export const frequencyLabel = (freq: string): string => {
  return FREQUENCY_LABELS[freq] || freq;
};

export const frequencyPeriodLabel = (freq: string): string => {
  const periods: Record<string, string> = {
    WEEKLY: 'semana',
    BIWEEKLY: '15 dias',
    MONTHLY: 'mês',
    QUARTERLY: 'trimestre',
    YEARLY: 'ano',
  };
  return periods[freq] || freq;
};
