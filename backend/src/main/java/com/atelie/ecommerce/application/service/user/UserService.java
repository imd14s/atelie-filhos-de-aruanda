package com.atelie.ecommerce.application.service.user;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * General application service for user management.
 * Provides shared retrieval logic across different administrative and customer-facing components.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    /**
     * Finds a user by email, strictly for application layer usage.
     * 
     * @param email User's unique identifier.
     * @return The user domain model.
     * @throws NotFoundException if not found.
     */
    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found with email: " + email));
    }

    /**
     * Counts users containing a specific role.
     * 
     * @param roleName String name of the role.
     * @return Count of matching users.
     */
    @Transactional(readOnly = true)
    public long countByRole(String roleName) {
        return userRepository.countByRole(roleName);
    }

    /**
     * Lists all staff members with administrative privileges (ADMIN or EMPLOYEE).
     * 
     * @return List of staff users.
     */
    @Transactional(readOnly = true)
    public List<User> findStaffUsers() {
        log.debug("Fetching list of all staff users (ADMIN/EMPLOYEE)");
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() != null && (u.getRole() == Role.ADMIN || u.getRole() == Role.EMPLOYEE))
                .collect(Collectors.toList());
    }
}
