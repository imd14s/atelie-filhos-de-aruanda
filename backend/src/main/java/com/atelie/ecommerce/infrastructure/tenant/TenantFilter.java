package com.atelie.ecommerce.infrastructure.tenant;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Component;

@Component
public class TenantFilter implements Filter {

	private static final String TENANT_HEADER = "X-Tenant-ID";

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {

		HttpServletRequest httpRequest = (HttpServletRequest) request;
		String tenantId = httpRequest.getHeader(TENANT_HEADER);

		if (tenantId != null && !tenantId.isBlank()) {
			TenantContext.setTenant(tenantId);
		}

		try {
			chain.doFilter(request, response);
		} finally {
			TenantContext.clear();
		}
	}
}
