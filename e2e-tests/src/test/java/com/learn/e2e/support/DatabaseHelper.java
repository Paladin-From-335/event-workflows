package com.learn.e2e.support;

import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.*;

import static org.assertj.core.api.Assertions.assertThat;

public class DatabaseHelper {

    public DatabaseHelper() {
    }

    public static <T> T queryForValue(PostgreSQLContainer db, String sql,
                                      Long parameter, Class<T> type) throws SQLException {
        try (Connection connection = DriverManager.getConnection(db.getJdbcUrl(), db.getUsername(), db.getPassword());
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, parameter);

            try (ResultSet result = statement.executeQuery()) {
                assertThat(result.next()).isTrue();
                T value = result.getObject(1, type);
                assertThat(result.next()).isFalse();
                return value;
            }
        }
    }
}
