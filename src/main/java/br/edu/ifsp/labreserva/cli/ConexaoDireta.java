package br.edu.ifsp.labreserva.cli;

import br.edu.ifsp.labreserva.dao.ConnectionFactory;
import br.edu.ifsp.labreserva.dao.DAOException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class ConexaoDireta implements ConnectionFactory {

    private static final String ARQUIVO_PROPS = "db.properties";

    private final String url;
    private final String usuario;
    private final String senha;

    public ConexaoDireta(String url, String usuario, String senha) {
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
        return new ConexaoDireta(url, user, pass);
    }

    public Connection abrirConexao() throws SQLException {
        return DriverManager.getConnection(url, usuario, senha);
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
        try (InputStream in = ConexaoDireta.class.getClassLoader().getResourceAsStream(ARQUIVO_PROPS)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new DAOException("Erro ao carregar " + ARQUIVO_PROPS, e);
        }
        return props;
    }
}
