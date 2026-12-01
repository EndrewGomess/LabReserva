package br.edu.ifsp.labreserva.dao;

import java.sql.Connection;
import java.sql.SQLException;

@FunctionalInterface
public interface ConnectionFactory {
    Connection abrirConexao() throws SQLException;

    default boolean testarConexao() {
        try (Connection conn = abrirConexao()) {
            return conn.isValid(3);
        } catch (SQLException e) {
            return false;
        }
    }
}
