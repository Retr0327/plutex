package io.plutex.integration.rdb.testing.internal.reset;

import io.plutex.integration.rdb.testing.api.reset.DatabaseReset;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;

final class JdbcDatabaseReset implements DatabaseReset {
  private final DataSource dataSource;
  private List<String> deleteStatements;

  JdbcDatabaseReset(DataSource dataSource) {
    this.dataSource = Objects.requireNonNull(dataSource);
  }

  @Override
  public void reset() {
    try (var connection = dataSource.getConnection()) {
      verifyTestDatabase(connection);
      var statements = deleteStatements(connection);

      connection.setAutoCommit(false);
      try {
        executeDeletes(connection, statements);
        connection.commit();
      } catch (SQLException | ReflectiveOperationException e) {
        connection.rollback();
        throw e;
      }
    } catch (SQLException | ReflectiveOperationException e) {
      throw new IllegalStateException("Failed to reset the test database", e);
    }
  }

  private List<String> deleteStatements(Connection connection) throws SQLException {
    if (Objects.isNull(deleteStatements)) {
      deleteStatements =
          DatabaseMetadataReader.deletionOrder(connection).stream()
              .map(table -> "DELETE FROM `" + table.replace("`", "``") + "`")
              .toList();
    }
    return deleteStatements;
  }

  private static void executeDeletes(Connection connection, List<String> statements)
      throws SQLException, ReflectiveOperationException {
    var properties = mysqlProperties(connection);
    if (Objects.isNull(properties)) {
      // Other drivers may continue a batch after an error.
      try (var statement = connection.createStatement()) {
        for (String sql : statements) {
          statement.executeUpdate(sql);
        }
      }
      return;
    }

    // Connector/J reads continueBatchOnError when the statement is created.
    try (var rewrite = BatchOption.set(properties, "rewriteBatchedStatements", true);
        var failFast = BatchOption.set(properties, "continueBatchOnError", false);
        var statement = connection.createStatement()) {
      for (String sql : statements) {
        statement.addBatch(sql);
      }
      statement.executeBatch();
    }
  }

  // Connector/J is only on the test runtime classpath.
  private static Object mysqlProperties(Connection connection)
      throws SQLException, ReflectiveOperationException {
    try {
      var mysql = Class.forName("com.mysql.cj.jdbc.JdbcConnection");
      return connection.isWrapperFor(mysql)
          ? mysql.getMethod("getPropertySet").invoke(connection.unwrap(mysql))
          : null;
    } catch (ClassNotFoundException ignored) {
      return null;
    }
  }

  private record BatchOption(Object property, Method setter, Object previous)
      implements AutoCloseable {
    static BatchOption set(Object properties, String name, boolean value)
        throws ReflectiveOperationException {
      Method getter = properties.getClass().getMethod("getBooleanProperty", String.class);
      var property = getter.invoke(properties, name);
      Method setter = property.getClass().getMethod("setValue", Object.class);
      var previous = property.getClass().getMethod("getValue").invoke(property);
      setter.invoke(property, value);
      return new BatchOption(property, setter, previous);
    }

    @Override
    public void close() throws ReflectiveOperationException {
      setter.invoke(property, previous);
    }
  }

  private static void verifyTestDatabase(Connection connection) throws SQLException {
    String serverId = System.getProperty("plutex.test.mysql.server-uuid");
    try (var statement = connection.createStatement();
        var row = statement.executeQuery("SELECT DATABASE(), @@server_uuid")) {
      if (Objects.isNull(serverId)
          || !row.next()
          || !"plutex_test".equals(row.getString(1))
          || !serverId.equals(row.getString(2))) {
        throw new IllegalStateException(
            "Database reset requires the Gradle integrationTest container");
      }
    }
  }
}
