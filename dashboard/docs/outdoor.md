# Dashboard - Configuração do Outdoor

## Objetivo Técnico

Oferecer ao administrador uma tela para cadastrar, editar, excluir e ordenar os banners do outdoor,
com prévia interativa e recorte das artes no tamanho exato.

## Localização

| Arquivo | Função |
|---------|--------|
| `src/pages/marketing/OutdoorPage.tsx` | Página `/marketing/outdoor`: prévia, lista, setas de ordem e drag & drop |
| `src/pages/marketing/outdoor/OutdoorBannerModal.tsx` | Popup de cadastro/edição com upload e destino |
| `src/pages/marketing/outdoor/OutdoorCropModal.tsx` | Moldura de recorte com `react-easy-crop` |
| `src/services/OutdoorBannerService.ts` | Todas as chamadas HTTP do módulo |
| `src/types/outdoor.ts` | Tipos que espelham os DTOs do backend |
| `src/utils/outdoorFormUtils.ts` | Dimensões, validação de URL e montagem do payload |
| `src/utils/imageUploadMode.ts` | Escolha entre upload com logo (padrão) e sem logo (`plain`) |

## Tecnologias

React 18, React Router, Tailwind CSS, Axios, Lucide, `react-easy-crop` 6.2.5, Jest + Testing Library.

## Contrato de UI

| Props | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| `banners` | `OutdoorBanner[]` | sim | Banners ordenados recebidos do serviço |
| `isOpen` | `boolean` | sim | Estado do popup (modal/crop) |
| `initialData` | `OutdoorBanner` | não | Banner em edição |
| `onSaved` | `() => void` | sim | Recarrega a lista após gravar |
| `onConfirm` | `(file: File) => void` | sim | Entrega a arte recortada ao popup |

**Estado:** `useState` para lista, índice da prévia, popup, ordenação e busca; `useEffect` para
carregar dados e debounce de 400 ms; `useToast` para feedback. Nenhuma chamada HTTP em componentes.

**Prévia:** o clique na arte leva ao destino cadastrado na mesma aba, igual à vitrine pública — sem
`target="_blank"` nem `rel`.

## Fluxo de cadastro

1. Administrador escolhe a arte desktop/mobile.
2. `OutdoorCropModal` permite arrastar, ampliar (zoom) e girar; `onCropComplete` devolve a área em pixels.
3. Canvas gera JPEG exatamente em 1920x600 ou 800x600.
4. `MediaService.upload` salva **sem logo** (`POST /api/media`).
5. O destino é escolhido em uma lista de variantes com busca (padrão do popup de cupom) ou em uma URL digitada.
6. `OutdoorBannerService.create/update` envia o payload validado.

## Dimensões exibidas

| Arte | Tamanho final | Uso |
|------|---------------|-----|
| Desktop | 1920x600 px | Carrossel full-width da Home |
| Mobile | 800x600 px | Mesma arte em telas estreitas (largura suficiente para alta densidade) |

## Blog sem logo

`RichTextEditor` recebe `imageUpload="plain"` em `BlogPostForm`. O helper `resolveImageUploader`
usa `MediaService.upload` nesse modo; o padrão `branded` continua usando `ProductService.uploadImage`
(com remoção de fundo e logo) para produtos, campanhas e carrinho abandonado.

## Garantia de Qualidade

- `outdoorFormUtils.test.ts`: dimensões, URLs válidas/inválidas (bloqueio de `javascript:`), payload e validação.
- `OutdoorPage.test.tsx`: estado vazio, setas da prévia, edição, exclusão, persistência da ordem e
  DDT de navegação na mesma aba para links internos e externos.
- `OutdoorBannerModal.test.tsx`: duas artes enviadas sem logo e payload com URL personalizada.
- `imageUploadMode.test.ts`: padrão com logo e modo `plain` sem logo.

Comandos: `npm run typecheck`, `npm run lint`, `npx jest Outdoor --runInBand`.
