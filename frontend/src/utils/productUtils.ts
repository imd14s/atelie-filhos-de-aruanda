import { Product } from '../types';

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

                if (!variantNameMatch && !parentNameMatch && !descriptionMatch) {
                    return; // Skip this variant that doesn't match search
                }
            }

            // Create a copy of product, but set parentVariantId for this specific variant
            // Keep original ID to ensure correct navigation to details page
            const { title, ...restOfProduct } = product;
            flattened.push({
                ...restOfProduct,
                name: variant.name,
                parentVariantId: variant.id
            });
        });
    });

    return flattened;
};
