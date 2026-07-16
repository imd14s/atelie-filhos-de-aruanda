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

function calculateScore(
  candidate: Product,
  currentCategoryId: string | null,
  currentVariant?: { color?: string; size?: string },
  historyCategoryIds?: Set<string>,
): number {
  let score = 0;

  if (candidate.categoryId === currentCategoryId) score += 10;

  if (historyCategoryIds?.has(candidate.categoryId ?? '')) score += 6;

  const coverVariant = candidate.variants?.find(v => v.isMain) || candidate.variants?.[0];
  if (coverVariant) {
    if (currentVariant?.color && coverVariant.color === currentVariant.color) score += 5;
    if (currentVariant?.size && coverVariant.size === currentVariant.size) score += 3;
  }

  if (candidate.averageRating != null && candidate.averageRating >= 4.0) score += 4;
  if (candidate.totalReviews != null && candidate.totalReviews > 0) score += 2;

  return score;
}

/**
 * Coleta candidatos de múltiplas fontes em paralelo, calcula score de
 * relevância e retorna os top N produtos (excluindo o produto atual).
 *
 * Fontes:
 *   A — Mesma categoria (peso +10) — size=50
 *   B — Histórico de navegação do usuário (peso +6) — size=20 por categoria
 *
 * Bônus adicionais: cor similar (+5), tamanho similar (+3),
 * rating >= 4 (+4), totalReviews > 0 (+2).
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

  const [candidatesA, historyResult] = await Promise.all([categoryPromise, historyPromise]);
  const candidatesB = historyResult.products;
  const historyCategoryIds = historyResult.categoryIds.size > 0 ? historyResult.categoryIds : undefined;

  const allCandidates = [...candidatesA, ...candidatesB];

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
    }));

  scoredCandidates.sort((a, b) => b.score - a.score);

  return scoredCandidates.slice(0, maxResults).map(item => toRecommendationCard(item.product));
}
