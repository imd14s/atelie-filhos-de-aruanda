package com.atelie.ecommerce.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

/**
 * DDT: S3StorageService unit test with mocked S3Client.
 * Uses Mockito to avoid requiring a real MinIO/S3 instance.
 */
@DisplayName("DDT: S3StorageService Unit Test")
class S3StorageServiceDDTTest {

	private S3StorageService s3StorageService;
	private S3Client s3Client;
	private final String BUCKET_NAME = "test-bucket";
	private final String PUBLIC_URL = "http://localhost:9000";

	@BeforeEach
	void setUp() {
        s3Client = Mockito.mock(S3Client.class);
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenReturn(PutObjectResponse.builder().build());
        when(s3Client.deleteObject(any(DeleteObjectRequest.class))).thenReturn(software.amazon.awssdk.services.s3.model.DeleteObjectResponse.builder().build());

		s3StorageService = new S3StorageService(s3Client);
		ReflectionTestUtils.setField(s3StorageService, "bucket", BUCKET_NAME);
		ReflectionTestUtils.setField(s3StorageService, "publicUrl", PUBLIC_URL);
	}

	/**
	 * Tests that uploading a non-image file calls S3Client.putObject
	 * and returns a URL containing the public URL, bucket, and file extension.
	 */
	@Test
	@DisplayName("[CF] Upload file successfully and verify URL format")
	void shouldUploadFileSuccessfully() {
		byte[] content = "test content".getBytes(StandardCharsets.UTF_8);
		MultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain", content);

		String url = s3StorageService.upload(file);

		assertThat(url).contains(PUBLIC_URL);
		assertThat(url).contains(BUCKET_NAME);
		assertThat(url).endsWith(".txt");
	verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
	}

	/**
	 * Tests that uploading an image file calls S3Client.putObject.
	 * The S3StorageService attempts WebP conversion with fallback to original format.
	 */
	@Test
	@DisplayName("[CF] Upload image should call S3Client putObject")
	void shouldUploadAndOptimizeImage() {
		byte[] content = new byte[100];
		MultipartFile file = new MockMultipartFile("image", "photo.jpg", "image/jpeg", content);

		String url = s3StorageService.upload(file);

		assertThat(url).contains(BUCKET_NAME);
		verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
	}

	/**
	 * Tests that deleting an object by public ID calls S3Client.deleteObject
	 * and returns "ok".
	 */
	@Test
	@DisplayName("[CF] Delete object from bucket successfully")
	void shouldDeleteFileSuccessfully() {
		String filename = "delete-me.txt";

		String result = s3StorageService.deleteByPublicId(filename);

		assertThat(result).isEqualTo("ok");
		verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
	}
}
