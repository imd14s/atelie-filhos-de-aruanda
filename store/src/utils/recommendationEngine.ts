import { Product } from '../types';
import { productService } from '../services/productService';
import { orderService } from '../services/orderService';
import { toRecommendationCard } from './productUtils';

export interface RecommendationInput {
  productId: string;
  categoryId: string | null;
  currentVariant?: { color?: string; size?: string };
  userId?: string | null;
}

const isRecentDate = (dateStr: string | undefined, days: number = 30): boolean => {
  if (!dateStr) return false;
  const date = new Date(dateStr);
  const cutoff = Date.now() - days * 24 * 60 * 60 * 1000;
  return date.getTime() > cutoff;
};

async function fetchHistoryCandidates(userId: string): Promise<{
  products: Product[];
  categoryIds: Set<string>;
}> {
  const historyProducts = await orderService.history.get();
  if (historyProducts.length === 0) return { products: [], categoryIds: new Set() };

  const categoryIds = [...new Set(historyProducts
    .map(p => p.categoryId)
    .filter((id): id is string => id != null))];

  if (categoryIds.length === 0) return { products: [], categoryIds: new Set() };

  const categoryResults = await Promise.allSettled(
    categoryIds.map(catId =>
      productService.getProducts({ categoryId: catId, size: 20 })
        .then(res => res.content),
    ),
  );

  const products = categoryResults
    .filter((r): r is PromiseFulfilledResult<Product[]> => r.status === 'fulfilled')
    .flatMap(r => r.value);

  return { products, categoryIds: new Set(categoryIds) };
}

async function fetchTrendingCandidates(): Promise<Product[]> {
  const response = await productService.getProducts({ size: 30 }).catch(() => null);
  if (!response) return [];

  return response.content
    .filter(p => p.averageRating != null)
    .sort((a, b) => (b.averageRating ?? 0) - (a.averageRating ?? 0))
    .slice(0, 20);
}

function calculateScore(
  candidate: Product,
  currentCategoryId: string | null,
  currentVariant?: { color?: string; size?: string },
  historyCategoryIds?: Set<string>,
): number {
  let score = 0;

  if (candidate.categoryId === currentCategoryId) score += 10;

  if (historyCategoryIds?.has(candidate.categoryId ?? '')) score += 10;

  const coverVariant = candidate.variants?.find(v => v.isMain) || candidate.variants?.[0];
  if (coverVariant) {
    if (currentVariant?.color && coverVariant.color === currentVariant.color) score += 5;
    if (currentVariant?.size && coverVariant.size === currentVariant.size) score += 3;
  }

  if (candidate.averageRating != null && candidate.averageRating >= 4.0) score += 6;
  if (candidate.totalReviews != null && candidate.totalReviews > 0) score += 4;

  const hasDiscount = candidate.originalPrice != null && candidate.originalPrice > candidate.price;
  if (hasDiscount) score += 3;

  if (isRecentDate(candidate.createdAt)) score += 2;

  return score;
}

/**
 * Coleta candidatos de 3 fontes em paralelo, calcula score de relevância,
 * distribui slots para garantir diversidade e retorna os top N produtos.
 *
 * Fontes:
 *   A — Mesma categoria (peso +10) — size=50
 *   B — Histórico de navegação do usuário (peso +10) — size=20 por categoria
 *   C — Mais bem avaliados (proxy de popularidade/alta) — top 20 por rating
 *
 * Bônus adicionais: cor similar (+5), tamanho similar (+3),
 * rating >= 4 (+6), totalReviews > 0 (+4), tem desconto (+3),
 * criado < 30 dias (+2).
 *
 * Distribuição dos slots (21):
 *   - Mínimo 5 do histórico (categorias diferentes da atual)
 *   - Mínimo 3 dos mais bem avaliados (fonte C)
 *   - Restante preenchido por score bruto
 *
 * @param input      — produto atual, categoria, variante corrente e userId
 * @param maxResults — limite do resultado (padrão 21)
 * @returns lista de produtos recomendados, ordenada por relevância
 */
export async function fetchRecommendations(
  input: RecommendationInput,
  maxResults: number = 21,
): Promise<Product[]> {
  const { productId, categoryId, currentVariant, userId } = input;

  const categoryPromise = categoryId
    ? productService.getProducts({ categoryId, size: 50 })
        .then(response => response.content)
        .catch(() => [] as Product[])
    : Promise.resolve([] as Product[]);

  const historyPromise = userId
    ? fetchHistoryCandidates(userId)
    : Promise.resolve({ products: [] as Product[], categoryIds: new Set<string>() });

  const trendingPromise = fetchTrendingCandidates();

  const [candidatesA, historyResult, trendingIds] = await Promise.all([
    categoryPromise,
    historyPromise,
    trendingPromise,
  ]);

  const candidatesB = historyResult.products;
  const historyCategoryIds = historyResult.categoryIds.size > 0 ? historyResult.categoryIds : undefined;

  const trendingSet = new Set(trendingIds.map(p => p.id));

  const allCandidates = [...candidatesA, ...candidatesB, ...trendingIds];

  if (allCandidates.length === 0) return [];

  const seenIds = new Set<string>();
  const scoredCandidates = allCandidates
    .filter(candidate => {
      if (candidate.id === productId) return false;
      if (seenIds.has(candidate.id)) return false;
      seenIds.add(candidate.id);
      return true;
    })
    .map(candidate => ({
      product: candidate,
      score: calculateScore(candidate, categoryId, currentVariant, historyCategoryIds),
      isHistoryDifferent: !!(historyCategoryIds?.has(candidate.categoryId ?? '') && candidate.categoryId !== categoryId),
      isTrending: trendingSet.has(candidate.id),
    }));

  if (scoredCandidates.length === 0) return [];

  scoredCandidates.sort((a, b) => b.score - a.score);

  const picked = new Set<string>();
  const finalCandidates: typeof scoredCandidates = [];

  const HISTORY_MIN = Math.min(5, maxResults);
  const TRENDING_MIN = Math.min(3, maxResults);

  const pickBest = (pool: typeof scoredCandidates, count: number) => {
    for (const candidate of pool) {
      if (finalCandidates.length >= maxResults) break;
      if (picked.has(candidate.product.id)) continue;
      picked.add(candidate.product.id);
      finalCandidates.push(candidate);
    }
  };

  const historyCandidates = scoredCandidates.filter(c => c.isHistoryDifferent);
  pickBest(historyCandidates, HISTORY_MIN);

  const trendingCandidates = scoredCandidates.filter(c => c.isTrending);
  pickBest(trendingCandidates, TRENDING_MIN);

  pickBest(scoredCandidates, maxResults);

  finalCandidates.sort((a, b) => b.score - a.score);

  return finalCandidates.map(item => toRecommendationCard(item.product));
}
