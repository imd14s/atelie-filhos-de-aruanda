import { Product, Variant } from '../types';

/**
 * Monta o caminho da página de produto a partir do slug público da variante
 * (sem IDs na URL). O slug é a chave canônica gerada pelo backend
 * (ex.: `saia-em-cetim-roxa`) e resolve o produto + variante no servidor.
 *
 *   /produto/saia-em-cetim-roxa
 *
 * Retorna `/produto` quando não há slug (situação que não deve ocorrer com
 * dados do backend; serve só para não gerar uma URL quebrada).
 */
export const buildProductPath = (slug: string | undefined | null): string =>
    slug ? `/produto/${slug}` : '/produto';

/**
 * Escolhe a variante "de capa" de um produto: a marcada com `isMain`, ou a
 * primeira da lista. O produto-pai funciona apenas como caixa que agrupa
 * variantes semelhantes — quem carrega `slug`, preço e nome públicos é a
 * variante.
 *
 * @param product - produto-pai (deve trazer ao menos uma variante)
 * @returns a variante de capa, ou `undefined` se o produto não tiver variantes
 */
const pickCoverVariant = (product: Product): Variant | undefined =>
    product.variants?.find(variant => variant.isMain) || product.variants?.[0];

/**
 * Resolve o slug público que deve aparecer na URL de um produto.
 * A listagem da API não devolve slug no produto-pai — ele vive na variante de
 * capa — então sempre caímos na variante quando o produto não traz o campo.
 *
 * @param product - produto vindo da listagem, favoritos ou recomendações
 * @returns slug da variante de capa, ou o slug do produto quando existir
 */
export const resolveProductSlug = (product: Product): string | undefined =>
    product.slug || pickCoverVariant(product)?.slug;

/**
 * Converte um produto-pai vindo da listagem num card que referencia sua
 * variante de capa (produto-variável), e não o pai. Copia `slug`,
 * `parentVariantId` e `name` da variante para que o `ProductCard` linke para
 * `/produto/<slug-da-variante>` em vez de cair numa URL sem slug (o pai não
 * possui slug). Usado nas recomendações ("Você também vai amar").
 *
 * @param product - produto-pai com variantes
 * @returns produto achatado apontando para a variante de capa; se não houver
 *          variante, devolve o produto original inalterado
 */
export const toRecommendationCard = (product: Product): Product => {
    const coverVariant = pickCoverVariant(product);
    if (!coverVariant) return product;
    return {
        ...product,
        name: coverVariant.name,
        slug: coverVariant.slug,
        parentVariantId: coverVariant.id
    };
};

/**
 * Folds a string for accent/case-insensitive comparison: lowercases and strips
 * diacritics (e.g. "Candomblé" -> "candomble"). Mirrors the SQL translate()
 * folding used by the backend storefront search so client and server agree.
 *
 * @param value - raw text (may be undefined/null)
 * @returns lowercased, accent-free text ("" when value is missing)
 */
const foldForSearch = (value: string | undefined | null): string =>
    (value ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();

/**
 * Strips a single trailing plural "s" from a token to bridge PT-BR plurals
 * ("saias" -> "saia"). Single-character tokens are left untouched so a lone "s"
 * still searches for "s". Mirrors ProductSpecification.stripPluralSuffix on the
 * backend.
 *
 * @param token - already folded token
 * @returns token without its trailing plural "s", or the original token
 */
const stripPluralSuffix = (token: string): string =>
    token.length > 1 && token.endsWith('s') ? token.slice(0, -1) : token;

/**
 * Tokenizes a raw search term the same way the backend does: folds accents,
 * splits on whitespace and strips each token's plural "s". Empty/whitespace
 * input yields an empty list.
 *
 * @param query - raw search term typed by the customer
 * @returns list of folded, plural-stripped tokens
 */
const tokenizeSearch = (query: string): string[] =>
    foldForSearch(query)
        .split(/\s+/)
        .filter(token => token.length > 0)
        .map(stripPluralSuffix);

/**
 * Flattens a product list, transforming each variant into a separate item.
 * If a product has no variants, it remains as a single item.
 *
 * When a search term is given, a variant is kept only if EVERY token matches
 * (AND) as an accent-insensitive substring of the variant name, color OR size.
 * This mirrors the backend storefront search (ProductSpecification.storefrontSearch)
 * so the client never re-filters away results the server already matched — e.g.
 * "saia cetim", "saias" (plural) and "saia preta" (token across name+color) all
 * keep the right variants instead of failing a naive contiguous includes().
 *
 * @param products - Original product list (parent)
 * @param query - Optional search term to filter specific variants
 * @returns Flattened product list for individual display
 */
export const flattenProducts = (products: Product[], query?: string): Product[] => {
    const flattened: Product[] = [];
    const tokens = query ? tokenizeSearch(query) : [];
    const hasQuery = tokens.length > 0;

    products.forEach(product => {
        // If product has no variants, treat as single item
        if (!product.variants || product.variants.length === 0) {
            if (!hasQuery) {
                flattened.push(product);
            }
            return;
        }

        // If variants exist, create a "pseudo-product" for each
        product.variants.forEach(variant => {
            // If query exists, variant only enters when every token matches its
            // name, color OR size (AND between tokens, OR between fields).
            if (hasQuery) {
                const haystacks = [
                    foldForSearch(variant.name),
                    foldForSearch(variant.color),
                    foldForSearch(variant.size)
                ];
                const matchesAllTokens = tokens.every(token =>
                    haystacks.some(field => field.includes(token))
                );

                if (!matchesAllTokens) {
                    return; // Skip this variant that doesn't match every token
                }
            }

            // Create a copy of product, but set parentVariantId for this specific variant
            // Keep original ID to ensure correct navigation to details page
            const { ...restOfProduct } = product;
            flattened.push({
                ...restOfProduct,
                name: variant.name,
                slug: variant.slug,
                parentVariantId: variant.id
            });
        });
    });

    return flattened;
};
