import { Product } from '../types';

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
 * Flattens a product list, transforming each variant into a separate item.
 * If a product has no variants, it remains as a single item.
 * 
 * @param products - Original product list (parent)
 * @param query - Optional search term to filter specific variants
 * @returns Flattened product list for individual display
 */
export const flattenProducts = (products: Product[], query?: string): Product[] => {
    const flattened: Product[] = [];
    const normalizedQuery = query?.toLowerCase().trim();

    products.forEach(product => {
        // If product has no variants, treat as single item
        if (!product.variants || product.variants.length === 0) {
            // If query exists, check if product name or description matches
            if (normalizedQuery) {
                const matches = (product.title || product.name || '').toLowerCase().includes(normalizedQuery) || 
                                product.description.toLowerCase().includes(normalizedQuery);
                if (matches) flattened.push(product);
            } else {
                flattened.push(product);
            }
            return;
        }

        // If variants exist, create a "pseudo-product" for each
        product.variants.forEach(variant => {
            // If query exists, variant only enters if it or parent matches term
            if (normalizedQuery) {
                const variantNameMatch = variant.name.toLowerCase().includes(normalizedQuery);
                const parentNameMatch = (product.title || product.name || '').toLowerCase().includes(normalizedQuery);
                const descriptionMatch = (variant.description || '').toLowerCase().includes(normalizedQuery) || 
                                         product.description.toLowerCase().includes(normalizedQuery);
                const colorMatch = (variant.color || '').toLowerCase().includes(normalizedQuery);
                const sizeMatch = (variant.size || '').toLowerCase().includes(normalizedQuery);

                if (!variantNameMatch && !parentNameMatch && !descriptionMatch && !colorMatch && !sizeMatch) {
                    return; // Skip this variant that doesn't match search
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
