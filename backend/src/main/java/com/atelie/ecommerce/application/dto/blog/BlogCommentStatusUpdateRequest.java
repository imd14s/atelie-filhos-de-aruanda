package com.atelie.ecommerce.application.dto.blog;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCommentStatusUpdateRequest {
    private String status; // PENDING, APPROVED, REJECTED
}
