# ⚙️ Google AdSense - Guia de Integração Frontend

> **Nota:** Este documento é um guia técnico de integração **exclusivamente frontend**. O backend não possui endpoints específicos para AdSense. A renderização de anúncios é um processo estritamente client-side (navegador).

## Como a Monetização Funciona (O Leilão do AdSense)

O ecossistema do AdSense opera com base em um leilão em tempo real. O fluxo é o seguinte:

1. **Disponibilização de Espaço**: Você mapeia áreas no front-end do seu blog onde os anúncios podem aparecer.
2. **O Leilão**: Quando um usuário acessa a página, o algoritmo do Google avalia o perfil do visitante e o contexto do seu conteúdo. Anunciantes (via Google Ads) dão lances automáticos em milissegundos para aparecer naquele espaço específico.
3. **Exibição e Faturamento**: O anúncio vencedor (maior lance) é exibido. O Google cobra do anunciante e repassa uma porcentagem desse valor para você. O pagamento geralmente é calculado por RPM (Receita por Mil Impressões) ou CPC (Custo Por Clique).

## Implementação Técnica no Front-end (React/Vite + TypeScript)

Como a plataforma é uma SPA (Single Page Application), a integração do AdSense exige atenção extra. O back-end (Java/Spring Boot) não sofre nenhuma alteração, pois a renderização de anúncios é estritamente client-side.

O Google AdSense exige que você insira um script global e as tags de bloco de anúncio (`<ins>`). Para manter a base de código alinhada às boas práticas de TypeScript, você deve tipar a janela global antes de injetar os anúncios.

### 1. Inserção do Script Global

O script oficial de rastreamento e carregamento assíncrono deve ser colocado no `<head>` do arquivo `index.html` raiz do Vite:

```html
<script async src="https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=ca-pub-SEU_ID_DE_PUBLISHER" crossorigin="anonymous"></script>
```

### 2. Declaração Estrita de Tipagem

Crie ou atualize seu arquivo de definições globais (ex: `src/types/global.d.ts`) para tipar o objeto injetado pelo Google de forma segura:

```typescript
export {};

declare global {
  interface Window {
    adsbygoogle: Array<Record<string, unknown>>;
  }
}
```

### 3. Componente React Isolado para o Blog

Crie um componente dedicado e tipado para envelopar os anúncios do blog:

```typescript
import { useEffect } from 'react';

interface AdBannerProps {
  adClient: string;
  adSlot: string;
  adFormat?: string;
  fullWidthResponsive?: boolean;
}

export const AdBanner = ({
  adClient,
  adSlot,
  adFormat = 'auto',
  fullWidthResponsive = true,
}: AdBannerProps) => {
  useEffect(() => {
    try {
      if (typeof window !== 'undefined') {
        window.adsbygoogle = window.adsbygoogle || [];
        window.adsbygoogle.push({});
      }
    } catch (error) {
      console.error('Falha ao inicializar o slot do AdSense:', error);
    }
  }, []);

  return (
    <ins
      className="adsbygoogle"
      style={{ display: 'block' }}
      data-ad-client={adClient}
      data-ad-slot={adSlot}
      data-ad-format={adFormat}
      data-full-width-responsive={fullWidthResponsive ? 'true' : 'false'}
    />
  );
};
```

**Nota de Arquitetura**: Em uma navegação SPA típica do React, o componente é desmontado e montado ao trocar de página. O `useEffect` acionará um novo `.push({})` no array global do Google, garantindo que o novo bloco injetado receba um anúncio atualizado para a rota ativa do blog.

## Requisitos Oficiais de Aprovação

A inserção do código não garante a exibição imediata. Ao finalizar a integração, a infraestrutura do seu e-commerce passará por uma revisão automatizada e manual do Google:

| Critério | Descrição |
|----------|-----------|
| **Propriedade do Domínio** | Você deve ter o controle absoluto sobre o código-fonte HTML |
| **Volume de Conteúdo** | Conteúdo original, denso e legível. O blog será sua principal âncora |
| **Conformidade de Políticas** | Tolerância zero para cliques incentivados |
| **Idade** | Obrigatório ser maior de 18 anos |

## Diretrizes de UX para Anúncios no Blog

### Prós

- Monetização de tráfego de topo de funil (visitantes que não compram imediatamente)
- Custeio da operação (infraestrutura, banco de dados)
- Receita passiva por RPM ou CPC

### Contras

- **Banner Blindness**: Mais de 56% dos anúncios gráficos sequer são notados
- **Sobrecarga Cognitiva**: Aumento do Bounce Rate se layout for poluído
- **Queda de Performance**: Scripts de terceiros impactam LCP e SEO

### Recomendação

A regra de ouro é a **Integração Nativa e o Minimalismo**: anúncios que parecem parte fluida do conteúdo (respeitando paleta de cores, espaçamento adequado) protegem a elegância do front-end e geram mais receita.

---

## Bloco para MASTER_INDEX.md

```markdown
### ⚙️ Google AdSense
- **Arquivo:** `docs/spec/google-adsense.md`
- **Domínio:** Frontend / Monetization
- **Descrição:** Guia de integração do Google AdSense no blog (frontend React/TypeScript)
```
