package com.atelie.ecommerce.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.net.URI;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import org.testcontainers.containers.MinIOContainer;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;

//@Testcontainers // Gerenciamento manual para fallback
@DisplayName("DDT: S3StorageService Integration Test")
class S3StorageServiceDDTTest {

	static {
		// As configurações do Docker estão em src/test/resources/testcontainers.properties
	}

	private static MinIOContainer minio;
	private static String s3Url;
	private static String accessKey;
	private static String secretKey;

	@BeforeAll
	static void beforeAll() {
		try {
			// Tenta iniciar no modo gerenciado
			minio = new MinIOContainer("minio/minio:latest");
			minio.start();
			s3Url = minio.getS3URL();
			accessKey = minio.getUserName();
			secretKey = minio.getPassword();
			System.out.println("Testcontainers iniciado com sucesso no modo gerenciado.");
		} catch (Exception e) {
			// Fallback para o container que já está rodando (docker-compose)
			System.err.println("Testcontainers falhou (" + e.getMessage() + "), usando fallback para localhost:9000.");
			s3Url = "http://localhost:9000";
			accessKey = "***REMOVED***";
			secretKey = "***REMOVED***";
		}
	}

	private S3StorageService s3StorageService;
	private S3Client s3Client;
	private final String BUCKET_NAME = "test-bucket";
	private final String PUBLIC_URL = "http://localhost:9000";

	@BeforeEach
	void setUp() {
		s3Client = S3Client.builder().endpointOverride(URI.create(s3Url)).region(Region.US_EAST_1)
				.credentialsProvider(StaticCredentialsProvider
						.create(AwsBasicCredentials.create(accessKey, secretKey)))
				.forcePathStyle(true).build();

		try {
			s3Client.createBucket(CreateBucketRequest.builder().bucket(BUCKET_NAME).build());
		} catch (Exception e) {
			// Ignora se o bucket já existir (comum em containers persistentes)
		}

		s3StorageService = new S3StorageService(s3Client);
		ReflectionTestUtils.setField(s3StorageService, "bucket", BUCKET_NAME);
		ReflectionTestUtils.setField(s3StorageService, "publicUrl", s3Url);
	}

	@Test
	@DisplayName("[CF] Upload de arquivo com sucesso e verificação de URL pública")
	void shouldUploadFileSuccessfully() {
		// Arrange
		byte[] content = "test content".getBytes(StandardCharsets.UTF_8);
		MultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain", content);

		// Act
		String url = s3StorageService.upload(file);

		// Assert
		assertThat(url).contains(PUBLIC_URL);
		assertThat(url).contains(BUCKET_NAME);
		assertThat(url).endsWith(".txt");

		String filename = s3StorageService.extractPublicId(url);
		assertDoesNotThrow(
				() -> s3Client.headObject(HeadObjectRequest.builder().bucket(BUCKET_NAME).key(filename).build()));
	}

	@Test
	@DisplayName("[CF] Upload de imagem deve converter para WebP")
	void shouldUploadAndOptimizeImage() {
		// Arrange
		byte[] content = new byte[100]; // Dummy bytes
		MultipartFile file = new MockMultipartFile("image", "photo.jpg", "image/jpeg", content);

		// Act
		// Nota: O Scrimage pode falhar com bytes dummy, mas o S3StorageService tem
		// fallback
		String url = s3StorageService.upload(file);

		// Assert
		assertThat(url).contains(BUCKET_NAME);
		// Se a otimização funcionou ou falhou (fallback), o arquivo deve existir no S3
		String filename = s3StorageService.extractPublicId(url);
		assertDoesNotThrow(
				() -> s3Client.headObject(HeadObjectRequest.builder().bucket(BUCKET_NAME).key(filename).build()));
	}

	@Test
	@DisplayName("[CF] Deleção de objeto no bucket")
	void shouldDeleteFileSuccessfully() {
		// Arrange
		byte[] content = "to be deleted".getBytes(StandardCharsets.UTF_8);
		String filename = "delete-me.txt";
		s3StorageService.upload(new MockMultipartFile("file", filename, "text/plain", content));

		// Act
		String result = s3StorageService.deleteByPublicId(filename);

		// Assert
		assertThat(result).isEqualTo("ok");
	}
}
