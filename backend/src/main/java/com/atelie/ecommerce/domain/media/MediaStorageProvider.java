package com.atelie.ecommerce.domain.media;


import org.springframework.web.multipart.MultipartFile;
/**
 * Interface for media storage providers.
 * Implementations: S3StorageService (prod-vps), CloudinaryService (legacy-cloud), LocalStorageService (dev/test).
 * 
 * This interface abstracts the storage backend, allowing seamless switching
 * between cloud storage (S3/MinIO, Cloudinary) and local filesystem without code changes.
 */
public interface MediaStorageProvider {

    /**
     * Uploads a file and returns the public URL.
     * 
     * @param file The file to upload
     * @return The public URL of the uploaded file
     */
    String upload(MultipartFile file);

    /**
     * Uploads raw bytes and returns the public URL.
     * 
     * @param bytes The file content in bytes
     * @return The public URL of the uploaded file
     */
    String upload(byte[] bytes);

    /**
     * Deletes a file by its public ID.
     * 
     * @param publicId The public identifier of the file
     * @param resourceType The type of resource (image, video, etc.)
     * @return Result of the deletion operation
     */
    String deleteByPublicId(String publicId, String resourceType);

    /**
     * Deletes a file by its public ID (defaults to image type).
     * 
     * @param publicId The public identifier of the file
     * @return Result of the deletion operation
     */
    String deleteByPublicId(String publicId);

    /**
     * Extracts the public ID from a URL.
     * 
     * @param url The full URL of the file
     * @return The public identifier
     */
    String extractPublicId(String url);

    /**
     * Transforms an image URL to WebP format (if supported).
     * For local storage, returns the URL unchanged.
     * 
     * @param url The original URL
     * @return The transformed URL or original if transformation not supported
     */
    String transformToWebP(String url);
}
