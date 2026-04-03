package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserPromotionServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserPromotionService userPromotionService;

    @Test
    void promoteUser_ByAdmin_ShouldSucceed() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        
        User admin = User.builder().role(Role.ADMIN).build();
        User employee = User.builder().role(Role.EMPLOYEE).build();

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(employee));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        User result = userPromotionService.promoteUser(adminId, targetId, "ADMIN");

        assertEquals(Role.ADMIN, result.getRole());
        verify(userRepository).save(any());
    }

    @Test
    void promoteUser_ByEmployee_ShouldFail() {
        UUID employeeId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        
        User employee = User.builder().role(Role.EMPLOYEE).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));

        assertThrows(BusinessException.class, () -> 
            userPromotionService.promoteUser(employeeId, targetId, "ADMIN")
        );
    }

    @Test
    void promoteUser_Customer_ShouldFail() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        
        User admin = User.builder().role(Role.ADMIN).build();
        User customer = User.builder().role(Role.CUSTOMER).build();

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(customer));

        assertThrows(BusinessException.class, () -> 
            userPromotionService.promoteUser(adminId, targetId, "ADMIN")
        );
    }

    @Test
    void canAccessDashboard_Rules() {
        assertTrue(userPromotionService.canAccessDashboard("ADMIN"));
        assertTrue(userPromotionService.canAccessDashboard("EMPLOYEE"));
        assertFalse(userPromotionService.canAccessDashboard("CUSTOMER"));
    }

    @Test
    void canAccessFrontend_Rules() {
        assertTrue(userPromotionService.canAccessFrontend("ADMIN"));
        assertTrue(userPromotionService.canAccessFrontend("CUSTOMER"));
        assertFalse(userPromotionService.canAccessFrontend("EMPLOYEE"));
    }
}
