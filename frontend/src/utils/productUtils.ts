import { Product } from '../types';

/**
 * Achatata uma lista de produtos, transformando cada variante em um item separado.
 * Se um produto não tiver variantes, ele permanece como um único item.
 * 
 * @param products Lista original de produtos (pai)
 * @param query Termo de busca opcional para filtrar variantes específicas
 * @returns Lista de produtos "achatada" para exibição individual
 */
export const flattenProducts = (products: Product[], query?: string): Product[] => {
    const flattened: Product[] = [];
    const normalizedQuery = query?.toLowerCase().trim();

    products.forEach(product => {
        // Se o produto não tiver variantes, tratamos como um item único
        if (!product.variants || product.variants.length === 0) {
            // Se houver query, verifica se o nome do produto ou descrição batem
            if (normalizedQuery) {
                const matches = (product.title || product.name || '').toLowerCase().includes(normalizedQuery) || 
                                product.description.toLowerCase().includes(normalizedQuery);
                if (matches) flattened.push(product);
            } else {
                flattened.push(product);
            }
            return;
        }

        // Se tiver variantes, criamos um "pseudo-produto" para cada uma
        product.variants.forEach(variant => {
            // Se houver query, a variante só entra se ela ou o pai baterem com o termo
            if (normalizedQuery) {
                const variantNameMatch = variant.name.toLowerCase().includes(normalizedQuery);
                const parentNameMatch = (product.title || product.name || '').toLowerCase().includes(normalizedQuery);
                const descriptionMatch = (variant.description || '').toLowerCase().includes(normalizedQuery) || 
                                         product.description.toLowerCase().includes(normalizedQuery);

                if (!variantNameMatch && !parentNameMatch && !descriptionMatch) {
                    return; // Pula esta variante que não condiz com a busca
                }
            }

            // Criamos uma cópia do produto, mas setamos o parentVariantId para esta variante específica
            // Mantemos o ID original para garantir a navegação correta para a página de detalhes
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
