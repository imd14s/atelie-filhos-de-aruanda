package com.atelie.ecommerce.domain.media;

import org.springframework.web.multipart.MultipartFile;

/**
 * Interface for media storage providers. Única implementação:
 * {@link com.atelie.ecommerce.infrastructure.service.media.LocalStorageService}
 * (filesystem local). Abstrai o backend de armazenamento de mídia.
 */
public interface MediaStorageProvider {

	/**
	 * Uploads a file and returns the public URL.
	 *
	 * @param file
	 *            The file to upload
	 * @return The public URL of the uploaded file
	 */
	String upload(MultipartFile file);

	/**
	 * Uploads an image of a product/variant, applying the project watermark
	 * (bottom-right) and converting it to WebP before storing. Non-image files
	 * (e.g. videos) are stored unchanged. Use this for product/variant media so
	 * the catalog is normalized; other media (reviews, blog, profile) keep using
	 * {@link #upload(MultipartFile)}.
	 *
	 * @param file
	 *            The product/variant media to upload
	 * @return The public URL of the stored file (a {@code .webp} URL for images)
	 */
	String uploadProductImage(MultipartFile file);

	/**
	 * Uploads raw bytes and returns the public URL.
	 *
	 * @param bytes
	 *            The file content in bytes
	 * @return The public URL of the uploaded file
	 */
	String upload(byte[] bytes);

	/**
	 * Deletes a file by its public ID.
	 *
	 * @param publicId
	 *            The public identifier of the file
	 * @param resourceType
	 *            The type of resource (image, video, etc.)
	 * @return Result of the deletion operation
	 */
	String deleteByPublicId(String publicId, String resourceType);

	/**
	 * Deletes a file by its public ID (defaults to image type).
	 *
	 * @param publicId
	 *            The public identifier of the file
	 * @return Result of the deletion operation
	 */
	String deleteByPublicId(String publicId);

	/**
	 * Extracts the public ID from a URL.
	 *
	 * @param url
	 *            The full URL of the file
	 * @return The public identifier
	 */
 String extractPublicId(String imageUrl);

 String transformToWebP(String imageUrl);
}
