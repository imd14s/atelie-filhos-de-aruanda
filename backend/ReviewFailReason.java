import java.sql.*;
public class ReviewFailReason {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:postgresql://localhost:5432/atelie_db";
        try (Connection conn = DriverManager.getConnection(url, "atelie_user", "***REMOVED***")) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT id, product_id, user_id, rating, comment FROM reviews ORDER BY created_at DESC LIMIT 5;");
            System.out.println("--- Recent Reviews ---");
            while (rs.next()) {
                System.out.println("Review ID: " + rs.getString("id") + " | ProductID: " + rs.getString("product_id") + " | Rating: " + rs.getInt("rating"));
            }
        }
    }
}
