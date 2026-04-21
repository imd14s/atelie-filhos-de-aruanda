package com.atelie.ecommerce.application.dto.blog;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;




@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCommentRequest {
    private UUID postId;
    private String content;
}
