package io.plutex.integration.rdb.testing.internal.reset;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class DatabaseMetadataReader {
  private static final String TABLES =
      """
      SELECT t.table_name, k.referenced_table_name
      FROM information_schema.tables t
      LEFT JOIN information_schema.key_column_usage k
        ON k.table_schema = t.table_schema AND k.table_name = t.table_name
        AND k.referenced_table_schema = t.table_schema
      WHERE t.table_schema = DATABASE()
        AND t.table_type = 'BASE TABLE'
        AND t.table_name <> 'flyway_schema_history'
      """;

  static List<String> deletionOrder(Connection connection) throws SQLException {
    Map<String, Set<String>> parentsByTable = new HashMap<>();
    Map<String, Integer> childCounts = new HashMap<>();

    try (var statement = connection.createStatement();
        var rows = statement.executeQuery(TABLES)) {
      while (rows.next()) {
        String table = rows.getString(1);
        String parent = rows.getString(2);
        var parents = parentsByTable.computeIfAbsent(table, ignored -> new HashSet<>());

        if (Objects.nonNull(parent) && parents.add(parent)) {
          childCounts.merge(parent, 1, Integer::sum);
        }
      }
    }

    return sortForDeletion(parentsByTable, childCounts);
  }

  private static List<String> sortForDeletion(
      Map<String, Set<String>> parentsByTable, Map<String, Integer> childCounts) {
    List<String> order = new ArrayList<>(parentsByTable.size());

    for (String table : parentsByTable.keySet()) {
      if (!childCounts.containsKey(table)) {
        order.add(table);
      }
    }

    for (int i = 0; i < order.size(); i++) {
      String table = order.get(i);
      for (String parent : parentsByTable.remove(table)) {
        int remaining = childCounts.merge(parent, -1, Integer::sum);
        if (remaining == 0 && parentsByTable.containsKey(parent)) {
          order.add(parent);
        }
      }
    }

    if (!parentsByTable.isEmpty()) {
      throw new IllegalStateException("Cyclic foreign keys in test database: " + parentsByTable);
    }

    return List.copyOf(order);
  }

  private DatabaseMetadataReader() {}
}
