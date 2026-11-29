package br.edu.ifsp.labreserva.dao;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fabrica de conexoes JDBC simples para a Entrega Parcial.
 * Precedencia: propriedades JVM (-Dlabreserva.db.*), variaveis de ambiente (LABRESERVA_DB_*), db.properties.
 */
public class ConnectionFactory {

    private static final String ARQUIVO_PROPS = "db.properties";

    private final String url;
    private final String usuario;
    private final String senha;

    public ConnectionFactory(String url, String usuario, String senha) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("URL JDBC nao configurada.");
        }
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
    }

    public static ConnectionFactory aPartirDaConfiguracao() {
        Properties props = carregarArquivo();
        String url = ler("url", props);
        String user = ler("user", props);
        String pass = ler("password", props);
        return new ConnectionFactory(url, user, pass);
    }

    public Connection abrirConexao() throws SQLException {
        garantirDriver(url);
        return DriverManager.getConnection(url, usuario, senha);
    }

    public boolean testarConexao() {
        try (Connection conn = abrirConexao()) {
            return conn.isValid(3);
        } catch (SQLException e) {
            return false;
        }
    }

    private static void garantirDriver(String jdbcUrl) {
        try {
            if (jdbcUrl.startsWith("jdbc:mysql:")) {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } else if (jdbcUrl.startsWith("jdbc:h2:")) {
                Class.forName("org.h2.Driver");
            }
        } catch (ClassNotFoundException ignored) {
            // Driver tambem pode ser carregado via SPI do JDBC 4
        }
    }

    private static String ler(String chave, Properties arquivo) {
        String valor = System.getProperty("labreserva.db." + chave);
        if (valor == null) {
            valor = System.getenv("LABRESERVA_DB_" + chave.toUpperCase());
        }
        if (valor == null) {
            valor = arquivo.getProperty("db." + chave);
        }
        return valor;
    }

    private static Properties carregarArquivo() {
        Properties props = new Properties();
        try (InputStream in = ConnectionFactory.class.getClassLoader().getResourceAsStream(ARQUIVO_PROPS)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new DAOException("Erro ao carregar " + ARQUIVO_PROPS, e);
        }
        return props;
    }
}
