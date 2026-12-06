import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexaoDB {
    public static Connection conectar() throws SQLException {
        String host = System.getenv().getOrDefault("MYSQLHOST", "localhost");
        String port = System.getenv().getOrDefault("MYSQLPORT", "3307");
        String db = System.getenv().getOrDefault("MYSQLDATABASE", "cadastro_db");
        String user = System.getenv().getOrDefault("MYSQLUSER", "root");
        String pass = System.getenv().getOrDefault("MYSQLPASSWORD", "root");

        String url = String.format(
                "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true",
                host, port, db);

        return DriverManager.getConnection(url, user, pass);
    }
}