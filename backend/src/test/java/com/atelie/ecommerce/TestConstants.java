package com.atelie.ecommerce;

import java.util.UUID;

/**
 * Centraised constants for tests to ensure valid UUIDs and facilitate debugging.
 */
public class TestConstants {
    public static final String CUSTOMER_ID = "c0a80101-0000-0000-0000-000000000001";
    public static final String ADMIN_ID = "c0a80101-0000-0000-0000-000000000002";
    public static final String EMPLOYEE_ID = "c0a80101-0000-0000-0000-000000000003";
    public static final String PRODUCT_ID = "c0a80101-1111-1111-1111-111111111111";
    public static final String VARIANT_ID = "c0a80101-2222-2222-2222-222222222222";
    public static final String CATEGORY_ID = "c0a80101-3333-3333-3333-333333333333";
    public static final String TENANT_ID = "c0a80101-4444-4444-4444-444444444444";
    
    public static UUID customerUuid() { return UUID.fromString(CUSTOMER_ID); }
    public static UUID adminUuid() { return UUID.fromString(ADMIN_ID); }
    public static UUID employeeUuid() { return UUID.fromString(EMPLOYEE_ID); }
    public static UUID productUuid() { return UUID.fromString(PRODUCT_ID); }
    public static UUID variantUuid() { return UUID.fromString(VARIANT_ID); }
    public static UUID categoryUuid() { return UUID.fromString(CATEGORY_ID); }
    public static UUID tenantUuid() { return UUID.fromString(TENANT_ID); }
}
