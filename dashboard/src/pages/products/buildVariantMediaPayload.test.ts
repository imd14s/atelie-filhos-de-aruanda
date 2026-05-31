import { buildVariantMediaPayload } from './buildVariantMediaPayload';
import type { ProductVariant, ProductMedia } from '../../types/product';

/**
 * Regressão (TAREFA mídia-edição): ao editar um produto e adicionar uma imagem,
 * o arquivo era enviado ao storage mas NUNCA vinculado à variante, porque o
 * PATCH da variante não carregava o campo `media`. Esta matriz DDT fixa o
 * contrato do serializador que passou a alimentar esse campo.
 */
interface MediaPayloadScenario {
  readonly scenarioId: string;
  readonly description: string;
  readonly media: ProductMedia[];
  readonly resolve: (url: string) => string;
  readonly expected: ReadonlyArray<{ url: string; type: 'IMAGE' | 'VIDEO'; isCover: boolean; sortOrder: number }>;
}

const identity = (url: string) => url;

const buildVariant = (media: ProductMedia[]): ProductVariant =>
  ({ id: 'variant-1', sku: 'SKU-1', title: 'Variante', price: 10, stock: 1, media } as ProductVariant);

const matrix: readonly MediaPayloadScenario[] = [
  {
    scenarioId: 'T01',
    description: 'mídia existente + nova são ambas emitidas, preservando ordem',
    media: [
      { id: '10', url: 'http://h/a.jpg', type: 'IMAGE', isMain: true, isCover: false },
      { id: undefined, url: 'http://h/b.jpg', type: 'IMAGE', isMain: false, isCover: false },
    ],
    resolve: identity,
    expected: [
      { url: 'http://h/a.jpg', type: 'IMAGE', isCover: true, sortOrder: 0 },
      { url: 'http://h/b.jpg', type: 'IMAGE', isCover: false, sortOrder: 1 },
    ],
  },
  {
    scenarioId: 'T02',
    description: 'url blob recém-enviada é resolvida para a url final',
    media: [{ url: 'blob:preview-1', type: 'IMAGE', isMain: true, isCover: false, file: new File([], 'x') }],
    resolve: (url) => (url === 'blob:preview-1' ? 'http://h/uploaded.jpg' : url),
    expected: [{ url: 'http://h/uploaded.jpg', type: 'IMAGE', isCover: true, sortOrder: 0 }],
  },
  {
    scenarioId: 'BV01',
    description: 'blob não resolvido (upload não ocorreu) é descartado para não persistir link morto',
    media: [{ url: 'blob:never-uploaded', type: 'IMAGE', isMain: false, isCover: false }],
    resolve: identity,
    expected: [],
  },
  {
    scenarioId: 'BV02',
    description: 'lista vazia/ausente produz array vazio',
    media: [],
    resolve: identity,
    expected: [],
  },
  {
    scenarioId: 'T03',
    description: 'capa deriva de isMain (não de isCover), evitando reset da capa no replace',
    media: [
      { id: '1', url: 'http://h/a.jpg', type: 'IMAGE', isMain: false, isCover: true },
      { id: '2', url: 'http://h/b.jpg', type: 'IMAGE', isMain: true, isCover: false },
    ],
    resolve: identity,
    expected: [
      { url: 'http://h/a.jpg', type: 'IMAGE', isCover: false, sortOrder: 0 },
      { url: 'http://h/b.jpg', type: 'IMAGE', isCover: true, sortOrder: 1 },
    ],
  },
  {
    // Regressão do 404 na troca de capa: a capa antiga é removida do estado e a
    // nova entra como única mídia (isMain). O replace por URL do PATCH é a ÚNICA
    // reconciliação — emite só a nova capa, e o backend remove/limpa a antiga.
    // Antes existia um 2º passo (DELETE /media/{id} em media_assets) que corria
    // depois e dava 404 na linha que o PATCH já havia removido.
    scenarioId: 'T04',
    description: 'troca de capa: antiga removida do estado, nova enviada como capa única',
    media: [
      { id: undefined, url: 'http://h/new-cover.jpg', type: 'IMAGE', isMain: true, isCover: false },
    ],
    resolve: identity,
    expected: [
      { url: 'http://h/new-cover.jpg', type: 'IMAGE', isCover: true, sortOrder: 0 },
    ],
  },
];

describe('buildVariantMediaPayload — campo media do PATCH de variante', () => {
  for (const scenario of matrix) {
    it(`${scenario.scenarioId}: ${scenario.description}`, () => {
      const result = buildVariantMediaPayload(buildVariant(scenario.media), scenario.resolve);
      expect(result).toEqual(scenario.expected);
    });
  }
});
