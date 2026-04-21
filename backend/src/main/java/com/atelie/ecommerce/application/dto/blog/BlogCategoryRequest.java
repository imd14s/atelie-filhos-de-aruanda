package com.atelie.ecommerce.application.dto.blog;

import java.util.UUID;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;




@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCategoryRequest {
    @NotBlank(message = "O nome da categoria é obrigatório.")
    @NoMaliciousContent(message = "O nome da categoria contém caracteres ou padrões não permitidos")
    private String name;
    private UUID parentId;
    private Boolean active;
}
