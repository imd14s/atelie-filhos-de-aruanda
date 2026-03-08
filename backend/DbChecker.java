import java.sql.*;
public class DbChecker {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:postgresql://localhost:5432/atelie_db";
        try (Connection conn = DriverManager.getConnection(url, "atelie_user", "***REMOVED***")) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT p.name AS product, pv.sku AS variant, oi.product_id, oi.variant_id, o.status FROM order_items oi JOIN orders o ON oi.order_id = o.id LEFT JOIN products p ON oi.product_id = p.id LEFT JOIN product_variants pv ON oi.variant_id = pv.id WHERE o.status = 'DELIVERED' LIMIT 3;");
            System.out.println("--- Delivered Order Items ---");
            while (rs.next()) {
                System.out.println("Product: " + rs.getString("product") + " | Variant SKU: " + rs.getString("variant") + " | ProductID: " + rs.getString("product_id") + " | VariantID: " + rs.getString("variant_id"));
            }
        }
    }
}
