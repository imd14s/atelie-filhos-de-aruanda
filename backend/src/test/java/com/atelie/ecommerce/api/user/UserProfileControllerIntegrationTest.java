package com.atelie.ecommerce.api.user;

import com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest;
import com.atelie.ecommerce.application.service.user.UserDeletionService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserProfileControllerIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockBean
        private UserProfileService userProfileService;

        @MockBean
        private JpaUserRepository userRepository;

        @MockBean
        private UserDeletionService userDeletionService;

        @Test
        void changePassword_ValidRequest_ShouldReturnOk() throws Exception {
                UUID userId = UUID.randomUUID();
                UserPrincipal principal = new UserPrincipal(
                                userId.toString(),
                                "Test User",
                                "test@example.com",
                                "encoded-password",
                                "photo.jpg",
                                true,
                                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
                                false,
                                null, null, null, null, null);

                ChangePasswordRequest request = new ChangePasswordRequest("old-password", "new-password",
                                "new-password");
                var domainRequest = new com.atelie.ecommerce.application.dto.auth.ChangePasswordRequest("old-password", "new-password", "new-password");
                doNothing().when(userProfileService).changePassword(any(UUID.class), 
                    eq(domainRequest));

                mockMvc.perform(post("/api/users/profile/password")
                                .with(user(principal))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk());
        }

        @Test
        void changePassword_Unauthenticated_ShouldReturnUnauthorized() throws Exception {
                ChangePasswordRequest request = new ChangePasswordRequest("old-password", "new-password",
                                "new-password");

                mockMvc.perform(post("/api/users/profile/password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isUnauthorized());
        }
}
