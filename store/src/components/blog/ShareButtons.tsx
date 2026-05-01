import React from 'react';
import { Facebook, Twitter, Share2, Link as LinkIcon } from 'lucide-react';

interface ShareButtonsProps {
  title: string;
  url: string;
}

export const ShareButtons: React.FC<ShareButtonsProps> = ({ title, url: _url }) => {
  const shareUrl = encodeURIComponent(window.location.href);
  const shareTitle = encodeURIComponent(title);

  const handleShare = (platform: string) => {
    let shareLink = '';
    
    switch (platform) {
      case 'facebook':
        shareLink = `https://www.facebook.com/sharer/sharer.php?u=${shareUrl}`;
        break;
      case 'twitter':
        shareLink = `https://twitter.com/intent/tweet?url=${shareUrl}&text=${shareTitle}`;
        break;
      case 'whatsapp':
        shareLink = `https://wa.me/?text=${shareTitle}%20${shareUrl}`;
        break;
      case 'copy':
        navigator.clipboard.writeText(window.location.href);
        alert('Link copiado para a área de transferência!');
        return;
    }

    if (shareLink) {
      window.open(shareLink, '_blank', 'width=600,height=400');
    }
  };

  return (
    <div className="flex items-center gap-4" data-testid="share-buttons">
      <button
        onClick={() => handleShare('facebook')}
        className="p-3 rounded-full bg-[#1877F2] text-white hover:bg-[#166fe5] transition-colors"
        aria-label="Compartilhar no Facebook"
        data-testid="share-facebook"
      >
        <Facebook size={20} />
      </button>
      <button
        onClick={() => handleShare('twitter')}
        className="p-3 rounded-full bg-[#1DA1F2] text-white hover:bg-[#1a91da] transition-colors"
        aria-label="Compartilhar no Twitter"
        data-testid="share-twitter"
      >
        <Twitter size={20} />
      </button>
      <button
        onClick={() => handleShare('whatsapp')}
        className="p-3 rounded-full bg-[#25D366] text-white hover:bg-[#128C7E] transition-colors"
        aria-label="Compartilhar no WhatsApp"
        data-testid="share-whatsapp"
      >
        <Share2 size={20} />
      </button>
      <button
        onClick={() => handleShare('copy')}
        className="p-3 rounded-full bg-[var(--dourado-suave)] text-white hover:bg-[var(--azul-profundo)] transition-colors"
        aria-label="Copiar link"
        data-testid="share-copy"
      >
        <LinkIcon size={20} />
      </button>
    </div>
  );
};
