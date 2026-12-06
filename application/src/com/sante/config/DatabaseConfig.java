package com.sante.config;

import com.framework.annotation.Autowired;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConfig {

    @Autowired
    private com.framework.core.DatabaseConfig configuration;

    public Connection getConnection() throws SQLException {
        try {
            return configuration.getConnection();

        } catch (SQLException e) {
            throw e;

        } catch (Exception e) {
            throw new SQLException(
                    "Connexion MySQL impossible.",
                    e
            );
        }
    }
}