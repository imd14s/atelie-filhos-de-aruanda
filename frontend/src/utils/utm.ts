export function captureUTM() {
    const params = new URLSearchParams(window.location.search);
    const source = params.get('utm_source');
    const medium = params.get('utm_medium');
    const campaign = params.get('utm_campaign');

    if (source || medium || campaign) {
        const utm = {
            utm_source: source || '',
            utm_medium: medium || '',
            utm_campaign: campaign || '',
            timestamp: new Date().getTime()
        };
        sessionStorage.setItem('atelier_utm', JSON.stringify(utm));
    }
}

export function getUTM() {
    try {
        const stored = sessionStorage.getItem('atelier_utm');
        if (stored) {
            return JSON.parse(stored);
        }
    } catch(e) {
        console.error('Failed to parse UTMs', e);
    }
    return null;
}
