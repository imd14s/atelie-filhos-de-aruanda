/**
 * Normaliza URLs do YouTube para o formato de embed.
 * Suporta formatos: watch?v=, youtu.be/, shorts/, embed/, etc.
 * 
 * @param url A URL original do vídeo.
 * @returns A URL formatada para embed ou a original se não for reconhecida.
 */
export const normalizeYoutubeUrl = (url: string): string => {
    if (!url) return url;
    
    // Regex robusto para capturar ID de 11 caracteres do YouTube
    const regExp = /^.*(youtu.be\/|v\/|u\/\w\/|embed\/|watch\?v=|&v=|shorts\/)([^#&?]*).*/;
    const match = url.match(regExp);
    
    if (match && match[2].length === 11) {
        return `https://www.youtube.com/embed/${match[2]}`;
    }
    
    // Fallback: se a URL for "www.youtube.com/watch..." sem protocolo
    if (url.includes('youtube.com') && !url.includes('://')) {
        return normalizeYoutubeUrl(`https://${url}`);
    }
    
    return url;
};

/**
 * Extrai o ID do vídeo do YouTube de uma string HTML.
 * Busca por links <a> ou iframes que contenham URLs do YouTube.
 * 
 * @param html String HTML do conteúdo.
 * @returns O ID do vídeo (11 caracteres) ou null.
 */
export const extractYoutubeId = (html: string): string | null => {
    if (!html) return null;
    const regExp = /https?:\/\/(?:www\.)?(?:youtube\.com\/(?:[^/\n\s]+\/\S+\/|(?:v|e(?:mbed)?)\/|\S*?[?&]v=)|youtu\.be\/|youtube\.com\/shorts\/)([a-zA-Z0-9_-]{11})/;
    const match = html.match(regExp);
    return match ? match[1] : null;
};
/**
 * Utilitário para converter links do YouTube no conteúdo em iframes para o Preview.
 * Mantém a ordem exata em que foram inseridos no editor.
 */
export const parseVideoContent = (html: string): string => {
  if (!html) return html;
  const tempDiv = document.createElement('div');
  tempDiv.innerHTML = html;
  
  const links = tempDiv.querySelectorAll('a');
  links.forEach(link => {
    const href = link.getAttribute('href') || '';
    if (href.includes('youtube.com') || href.includes('youtu.be')) {
      const embedUrl = normalizeYoutubeUrl(href);
      const iframe = document.createElement('iframe');
      iframe.setAttribute('src', embedUrl);
      iframe.setAttribute('frameborder', '0');
      iframe.setAttribute('allowfullscreen', 'true');
      iframe.setAttribute('class', 'ql-video');
      iframe.setAttribute('style', 'aspect-ratio: 16/9; width: 100%; border-radius: 12px; margin: 1.5rem 0; box-shadow: 0 4px 12px rgba(0,0,0,0.05);');
      iframe.setAttribute('allow', 'accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share');
      
      link.parentNode?.replaceChild(iframe, link);
    }
  });

  return tempDiv.innerHTML;
};
