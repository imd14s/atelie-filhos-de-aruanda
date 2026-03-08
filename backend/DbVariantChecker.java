import java.sql.*;
public class DbVariantChecker {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:postgresql://localhost:5432/atelie_db";
        try (Connection conn = DriverManager.getConnection(url, "atelie_user", "***REMOVED***")) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT p.name, p.image_url AS prod_img, pv.image_url AS var_img FROM product_variants pv JOIN products p ON pv.product_id = p.id WHERE pv.id = 'fb9c34c8-5ccc-453d-84b1-5db9bfd1be3c';");
            System.out.println("--- Variant Image Test ---");
            while (rs.next()) {
                System.out.println("Prod: " + rs.getString("name") + " | P_Img: " + rs.getString("prod_img") + " | V_Img: " + rs.getString("var_img"));
            }
        }
    }
}
