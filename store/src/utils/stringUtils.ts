/**
 * String and HTML manipulation utilities.
 */

/**
 * Removes all HTML tags from a string.
 * Useful for generating text summaries or filling SEO metadata.
 */
export const stripHtml = (html: string): string => {
    if (!html) return '';
    return html.replace(/<[^>]*>/g, '').replace(/&nbsp;/g, ' ').trim();
};
