package com.atelie.ecommerce.application.service.catalog.feed;

import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * Implementation of GoogleShoppingFeedService that generates a Google Merchant Center
 * compliant RSS 2.0 XML feed from active products and their active variants.
 * Expects: ProductGateway to return active products, GoogleShoppingFeedProperties for config.
 * Returns: complete RSS 2.0 XML string with one item per active variant.
 */
@Service
public class GoogleShoppingFeedServiceImpl implements GoogleShoppingFeedService {

    private static final Logger log = LoggerFactory.getLogger(GoogleShoppingFeedServiceImpl.class);

    private static final String RSS_VERSION = "2.0";
    private static final String G_NAMESPACE = "http://base.google.com/ns/1.0";
    private static final String CONDITION_NEW = "new";
    private static final String AVAILABILITY_IN_STOCK = "in_stock";
    private static final String AVAILABILITY_OUT_OF_STOCK = "out_of_stock";
    private static final int MAX_ADDITIONAL_IMAGES = 10;
    private static final String CURRENCY = "BRL";
    private static final String SHIPPING_COUNTRY = "BR";
    private static final String SHIPPING_SERVICE = "Frete";
    private static final BigDecimal SHIPPING_PRICE = new BigDecimal("15.00");

    private final ProductGateway productGateway;
    private final GoogleShoppingFeedProperties feedProperties;
    private BrandIdentityService brandIdentityService;

    /**
     * Constructs the service with required dependencies.
     * @param productGateway gateway for accessing product data
     * @param feedProperties configuration properties for the feed
     */
    public GoogleShoppingFeedServiceImpl(ProductGateway productGateway, GoogleShoppingFeedProperties feedProperties) {
        this.productGateway = productGateway;
        this.feedProperties = feedProperties;
    }

    /**
     * Generates a Google Shopping RSS 2.0 XML feed containing all active product variants.
     * Iterates over all active products, filters active variants, and writes one <item> per variant.
     * Expects: productGateway to return active products.
     * Returns: well-formed XML string with rss, channel, and item elements.
     */
    @Override
    @Transactional(readOnly = true)
    public String generateFeed() {
        try {
            Page<Product> activeProducts = productGateway.findByActiveTrue(Pageable.unpaged());
            FeedIdentity identity = resolveIdentity();

            StringWriter stringWriter = new StringWriter();
            XMLOutputFactory outputFactory = XMLOutputFactory.newInstance();
            XMLStreamWriter writer = outputFactory.createXMLStreamWriter(stringWriter);

            writer.writeStartDocument("UTF-8", "1.0");
            writer.writeStartElement("rss");
            writer.writeAttribute("version", RSS_VERSION);
            writer.writeNamespace("g", G_NAMESPACE);

            writer.writeStartElement("channel");
            writer.writeStartElement("title");
            writer.writeCharacters(identity.storeName());
            writer.writeEndElement();
            writer.writeStartElement("link");
            writer.writeCharacters(identity.baseUrl());
            writer.writeEndElement();
            writer.writeStartElement("description");
            writer.writeCharacters(feedProperties.getStoreDescription());
            writer.writeEndElement();

            for (Product product : activeProducts) {
                if (product.getVariants() == null) {
                    continue;
                }
                for (ProductVariant variant : product.getVariants()) {
                    if (!Boolean.TRUE.equals(variant.getActive())) {
                        continue;
                    }
                    writeItem(writer, product, variant, identity);
                }
            }

            writer.writeEndElement(); // channel
            writer.writeEndElement(); // rss
            writer.writeEndDocument();
            writer.flush();
            writer.close();

            return stringWriter.toString();
        } catch (Exception exception) {
            log.error("Error generating Google Shopping feed", exception);
            throw new RuntimeException("Failed to generate Google Shopping feed", exception);
        }
    }

    /**
     * Writes a single <item> element for a product variant.
     * @param writer the XML stream writer
     * @param product the parent product
     * @param variant the product variant
     * @param identity store name, brand and site used in the feed
     * @throws Exception if XML writing fails
     */
    private void writeItem(XMLStreamWriter writer, Product product, ProductVariant variant, FeedIdentity identity)
            throws Exception {
        writer.writeStartElement("item");

        writeElement(writer, "g:id", variant.getId().toString());
        writeElement(writer, "g:title", resolveTitle(product, variant));
        writeElement(writer, "g:description", stripHtml(variant.getDescription()));
        writeElement(writer, "g:link", buildProductLink(identity.baseUrl(), variant.getSlug()));
        writeElement(writer, "g:image_link", resolveImageLink(product, variant));
        writeAdditionalImageLinks(writer, product);
        writeElement(writer, "g:condition", CONDITION_NEW);
        writeElement(writer, "g:availability", resolveAvailability(variant));
        if (variant.getOriginalPrice() != null && variant.getOriginalPrice().compareTo(variant.getPrice()) > 0) {
            writeElement(writer, "g:price", formatPrice(variant.getOriginalPrice()));
            writeElement(writer, "g:sale_price", formatPrice(variant.getPrice()));
        } else {
            writeElement(writer, "g:price", formatPrice(variant.getPrice()));
        }

        writeElement(writer, "g:brand", identity.brand());

        if (variant.getGtin() != null && !variant.getGtin().isBlank()) {
            writeElement(writer, "g:gtin", variant.getGtin());
            writeElement(writer, "g:identifier_exists", "yes");
        } else {
            writeElement(writer, "g:identifier_exists", "no");
        }

        writeElement(writer, "g:mpn", variant.getSku());
        writeElement(writer, "g:google_product_category", feedProperties.getDefaultCategoryId());
        writeElement(writer, "g:item_group_id", product.getId().toString());

        if (variant.getColor() != null && !variant.getColor().isBlank()) {
            writeElement(writer, "g:color", variant.getColor());
        }
        if (variant.getSize() != null && !variant.getSize().isBlank()) {
            writeElement(writer, "g:size", variant.getSize());
        }

        writeShippingBlock(writer);

        writer.writeEndElement(); // item
    }

    /**
     * Writes a simple XML element with text content.
     * @param writer the XML stream writer
     * @param elementName the element tag name
     * @param content the text content (will be escaped by XMLStreamWriter)
     * @throws Exception if XML writing fails
     */
    private void writeElement(XMLStreamWriter writer, String elementName, String content) throws Exception {
        if (content == null) {
            return;
        }
        writer.writeStartElement(elementName);
        writer.writeCharacters(content);
        writer.writeEndElement();
    }

    /**
     * Resolves the title for a variant, falling back to the product title.
     * @param product the parent product
     * @param variant the product variant
     * @return the variant title, or product title if variant title is null
     */
    private String resolveTitle(Product product, ProductVariant variant) {
        if (variant.getTitle() != null && !variant.getTitle().isBlank()) {
            return variant.getTitle();
        }
        return product.getTitle();
    }

    /**
     * Strips HTML tags from a description using Jsoup with Safelist.none().
     * @param description the raw HTML description
     * @return plain text with all HTML removed, or null if input is null
     */
    private String stripHtml(String description) {
        if (description == null) {
            return null;
        }
        return Jsoup.clean(description, "", Safelist.none());
    }

    /**
     * Builds the product page URL for the Google Shopping link field.
     * The store route is /produto/:slug (variant slug), the same canonical URL
     * used by sitemap.xml, llms.txt and the in-store navigation.
     * @param baseUrl store site without trailing slash
     * @param variantSlug public slug of the variant
     * @return the full URL following the /produto/{variantSlug} pattern
     */
    private String buildProductLink(String baseUrl, String variantSlug) {
        return baseUrl + "/produto/" + variantSlug;
    }

    /**
     * Resolves the main image link for a variant.
     * Priority: product cover image (isMain=true) → variant imageUrl → product first image.
     * @param product the parent product
     * @param variant the product variant
     * @return the image URL string, or null if no image available
     */
    private String resolveImageLink(Product product, ProductVariant variant) {
        String productCoverUrl = product.getImageUrl();
        if (productCoverUrl != null && !productCoverUrl.isBlank()) {
            return productCoverUrl;
        }
        if (variant.getImageUrl() != null && !variant.getImageUrl().isBlank()) {
            return variant.getImageUrl();
        }
        return null;
    }

    /**
     * Writes additional image links as repeated <g:additional_image_link> elements (one per URL),
     * capped at MAX_ADDITIONAL_IMAGES per the Google Merchant Center spec.
     */
    private void writeAdditionalImageLinks(XMLStreamWriter writer, Product product) throws Exception {
        if (product.getMedia() == null || product.getMedia().size() <= 1) {
            return;
        }
        List<String> additionalUrls = product.getMedia().stream()
                .filter(media -> media != null && media.getUrl() != null
                        && "IMAGE".equals(media.getType()) && !media.isMain())
                .map(ProductMedia::getUrl)
                .limit(MAX_ADDITIONAL_IMAGES)
                .toList();

        for (String url : additionalUrls) {
            writeElement(writer, "g:additional_image_link", url);
        }
    }

    /**
     * Writes a fixed shipping block for Google Shopping with country, service and price.
     * @param writer the XML stream writer
     * @throws Exception if XML writing fails
     */
    private void writeShippingBlock(XMLStreamWriter writer) throws Exception {
        writer.writeStartElement("g:shipping");
        writeElement(writer, "g:country", SHIPPING_COUNTRY);
        writeElement(writer, "g:service", SHIPPING_SERVICE);
        writeElement(writer, "g:price", formatPrice(SHIPPING_PRICE));
        writer.writeEndElement();
    }

    /**
     * Resolves the availability string based on stock and active status.
     * @param variant the product variant
     * @return "in stock" if stock > 0, "out of stock" otherwise
     */
    private String resolveAvailability(ProductVariant variant) {
        if (variant.getStock() != null && variant.getStock() > 0) {
            return AVAILABILITY_IN_STOCK;
        }
        return AVAILABILITY_OUT_OF_STOCK;
    }

    /**
     * Formats a BigDecimal price as "0.00 BRL" for Google Shopping.
     * @param price the price value
     * @return formatted price string with BRL currency suffix
     */
    private String formatPrice(BigDecimal price) {
        if (price == null) {
            return "0.00 " + CURRENCY;
        }
        return String.format(Locale.US, "%.2f " + CURRENCY, price);
    }

    /**
     * Receives the store identity (company profile). Optional: without it, the
     * feed uses only the values configured in application.yml.
     * @param brandIdentityService store identity
     */
    @Autowired(required = false)
    public void setBrandIdentityService(BrandIdentityService brandIdentityService) {
        this.brandIdentityService = brandIdentityService;
    }

    /**
     * Resolves the store name, brand and site for the feed. Values filled in the
     * company profile win; empty ones fall back to application.yml.
     * @return identity used in the feed
     */
    private FeedIdentity resolveIdentity() {
        BrandIdentity brand = BrandIdentityService.currentOrDefault(brandIdentityService);
        boolean hasCompanyName = !BrandIdentity.DEFAULT_STORE_NAME.equals(brand.storeName());
        String storeName = hasCompanyName ? brand.storeName() : feedProperties.getStoreName();
        String brandName = hasCompanyName ? brand.storeName() : feedProperties.getBrand();
        return new FeedIdentity(storeName, brandName, brand.siteOr(feedProperties.getBaseUrl()));
    }

    /**
     * Store identity used while writing one feed.
     * @param storeName channel title
     * @param brand     g:brand of each item
     * @param baseUrl   store site without trailing slash
     */
    private record FeedIdentity(String storeName, String brand, String baseUrl) {
    }
}
