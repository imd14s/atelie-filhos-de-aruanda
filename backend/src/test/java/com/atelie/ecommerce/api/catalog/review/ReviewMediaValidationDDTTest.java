package com.atelie.ecommerce.api.catalog.review;

import com.atelie.ecommerce.application.dto.catalog.ReviewCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.ReviewMediaRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewMediaValidationDDTTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Nested
    @DisplayName("Validação de ReviewMediaRequest")
    class ReviewMediaRequestValidation {

        @ParameterizedTest
        @MethodSource("provideReviewMediaScenarios")
        @DisplayName("[{0}] {1}")
        void validate_ReviewMediaRequest_Scenarios(MediaValidationScenario scenario) {
            ReviewMediaRequest request = new ReviewMediaRequest(scenario.url(), scenario.type());

            Set<ConstraintViolation<ReviewMediaRequest>> violations = validator.validate(request);

            if (scenario.isValid()) {
                assertTrue(violations.isEmpty(),
                    "Deveria ser válido: " + scenario.description() + " | Erros: " + violations);
            } else {
                assertTrue(violations.size() >= 1,
                    "Deveria ter erro(s): " + scenario.description() + " | Erros: " + violations);
                String allErrors = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("")
                    .toLowerCase();
                String expectedError = scenario.expectedError().toLowerCase();
                assertTrue(allErrors.contains(expectedError),
                    "Mensagem de erro incorreta. Esperado: " + scenario.expectedError() +
                    " | Obtido: " + allErrors);
            }
        }

        static Stream<MediaValidationScenario> provideReviewMediaScenarios() {
            return Stream.of(
                new MediaValidationScenario("CF", "URL válida Cloudinary", true,
                    "https://res.cloudinary.com/demo/image/upload/v12345/sample.jpg", "IMAGE", null),
                new MediaValidationScenario("CF", "URL válida Google Avatar", true,
                    "https://lh3.googleusercontent.com/a/photo.jpg", "IMAGE", null),
                new MediaValidationScenario("CF", "URL apenas https", true,
                    "https://res.cloudinary.com/demo/image/upload/v12345/sample.jpg", "IMAGE", null),
                new MediaValidationScenario("BC", "URL vazia", false,
                    "", "IMAGE", "URL da mídia é obrigatória"),
                new MediaValidationScenario("BC", "URL null", false,
                    null, "IMAGE", "URL da mídia é obrigatória"),
                new MediaValidationScenario("BC", "URL muito longa (>500)", false,
                    "https://res.cloudinary.com/demo/image/upload/v12345/" + "a".repeat(450) + ".jpg",
                    "IMAGE", "URL muito longa"),
                new MediaValidationScenario("BC", "URL com protocolo inválido", false,
                    "ftp://malicious.com/payload", "IMAGE", "url de mídia inválida"),
                new MediaValidationScenario("BC", "URL domínio não permitido", false,
                    "https://malicious-site.com/image.jpg", "IMAGE", "url de mídia inválida"),
                new MediaValidationScenario("SI", "Tipo VIDEO (não permitido)", false,
                    "https://res.cloudinary.com/demo/video/upload/v12345/video.mp4", "VIDEO", "Apenas imagens são permitidas"),
                new MediaValidationScenario("BC", "Tipo vazio", false,
                    "https://res.cloudinary.com/demo/image/upload/v12345/sample.jpg", "", "tipo da mídia é obrigatório"),
                new MediaValidationScenario("BC", "Tipo null", false,
                    "https://res.cloudinary.com/demo/image/upload/v12345/sample.jpg", null, "tipo da mídia é obrigatório"),
                new MediaValidationScenario("SI", "Tipo minúsculo (não permitido)", false,
                    "https://res.cloudinary.com/demo/image/upload/v12345/sample.jpg", "image", "Apenas imagens são permitidas")
            );
        }
    }

    @Nested
    @DisplayName("Validação de ReviewCreateRequest com mídia")
    class ReviewCreateRequestMediaValidation {

        @ParameterizedTest
        @MethodSource("provideReviewCreateMediaScenarios")
        @DisplayName("[{0}] {1}")
        void validate_ReviewCreateRequest_MediaScenarios(CreateMediaValidationScenario scenario) {
            List<ReviewMediaRequest> media = scenario.mediaUrls() != null
                ? scenario.mediaUrls().stream()
                    .map(url -> new ReviewMediaRequest(url, "IMAGE"))
                    .toList()
                : null;

            ReviewCreateRequest request = new ReviewCreateRequest(
                scenario.productId(),
                scenario.orderId(),
                scenario.rating(),
                scenario.comment(),
                media
            );

            Set<ConstraintViolation<ReviewCreateRequest>> violations = validator.validate(request);

            if (scenario.isValid()) {
                assertTrue(violations.isEmpty(),
                    "Deveria ser válido: " + scenario.description() + " | Erros: " + violations);
            } else {
                assertTrue(violations.size() >= 1,
                    "Deveria ter erro(s): " + scenario.description() + " | Violations: " + violations);
                String allErrors = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("")
                    .toLowerCase();
                String expectedError = scenario.expectedError().toLowerCase();
                assertTrue(allErrors.contains(expectedError),
                    "Mensagem de erro incorreta. Esperado: " + scenario.expectedError() +
                    " | Obtido: " + allErrors);
            }
        }

        static Stream<CreateMediaValidationScenario> provideReviewCreateMediaScenarios() {
            UUID productId = UUID.randomUUID();
            UUID orderId = UUID.randomUUID();

            return Stream.of(
                new CreateMediaValidationScenario("CF", "Sem mídia (null)", true,
                    productId, orderId, 5, "Ótimo produto", null, null),
                new CreateMediaValidationScenario("CF", "Sem mídia (lista vazia)", true,
                    productId, orderId, 5, "Ótimo produto", List.of(), null),
                new CreateMediaValidationScenario("CF", "Com 1 imagem válida", true,
                    productId, orderId, 5, "Ótimo produto",
                    List.of("https://res.cloudinary.com/demo/image/upload/v12345/img1.jpg"), null),
                new CreateMediaValidationScenario("CF", "Com 3 imagens válidas", true,
                    productId, orderId, 5, "Ótimo produto",
                    List.of(
                        "https://res.cloudinary.com/demo/image/upload/v12345/img1.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img2.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img3.jpg"
                    ), null),
                new CreateMediaValidationScenario("BC", "Com 4 imagens (excede limite)", false,
                    productId, orderId, 5, "Ótimo produto",
                    List.of(
                        "https://res.cloudinary.com/demo/image/upload/v12345/img1.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img2.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img3.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img4.jpg"
                    ), "máximo de 3"),
                new CreateMediaValidationScenario("BC", "Com 10 imagens (excede limite)", false,
                    productId, orderId, 5, "Ótimo produto",
                    List.of(
                        "https://res.cloudinary.com/demo/image/upload/v12345/img1.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img2.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img3.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img4.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img5.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img6.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img7.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img8.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img9.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v12345/img10.jpg"
                    ), "máximo de 3")
            );
        }
    }

    record MediaValidationScenario(
        String category,
        String description,
        boolean isValid,
        String url,
        String type,
        String expectedError
    ) {}

    record CreateMediaValidationScenario(
        String category,
        String description,
        boolean isValid,
        UUID productId,
        UUID orderId,
        Integer rating,
        String comment,
        List<String> mediaUrls,
        String expectedError
    ) {}
}