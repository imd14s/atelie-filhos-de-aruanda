package com.atelie.ecommerce.application.service.admin;


import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.application.service.admin.dto.AdminSummaryData;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import lombok.RequiredArgsConstructor;
/**
 * Service to aggregate administrative dashboard metrics.
 * Centralizes calculations that were previously in the API layer.
 */
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final OrderService orderService;
    private final UserRepository userRepository;

    /**
     * Retrieves consolidated metrics for the administrative dashboard.
     * 
     * @return AdminSummaryData containing sales, orders, and user counts.
     */
    @Transactional(readOnly = true)
    public AdminSummaryData getSummary() {
        BigDecimal totalSales = orderService.sumTotalSales();
        long pendingOrders = orderService.countPendingOrders();
        
        long totalUsers = userRepository.countByRole("CUSTOMER") + 
                         userRepository.countByRole("ADMIN") + 
                         userRepository.countByRole("EMPLOYEE");

        return AdminSummaryData.ofData(
                totalSales != null ? totalSales : BigDecimal.ZERO,
                pendingOrders,
                0, // activeTenants (Future planning)
                totalUsers
        );
    }
}
