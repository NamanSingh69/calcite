package org.apache.calcite.test;

import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

class ProbeTest {
  @Test void probe() throws Exception {
    final String ts = "(VALUES (TIMESTAMP '2020-01-01 10:00:00', 'b'),"
        + " (TIMESTAMP '2020-01-01 11:00:00', 'a'),"
        + " (TIMESTAMP '2020-01-02 09:00:00', 'c')) AS t(ts, name)";
    final String dec = "(VALUES (1.1, 2), (1.2, 1), (2.5, 0)) AS t(x, y)";
    final String str = "(SELECT CAST(s AS VARCHAR) AS s, y FROM (VALUES ('abcd', 2), ('abce', 1), ('b', 0)) AS v(s, y)) AS t";
    final String[] queries = {
        "SELECT CAST(ts AS DATE) AS d, name FROM " + ts + " ORDER BY d, name LIMIT 1",
        "SELECT CAST(ts AS DATE) AS d, name FROM " + ts + " ORDER BY d, name",
        "SELECT CAST(ts AS DATE) AS d, name FROM " + ts + " ORDER BY d, name OFFSET 1 ROWS",
        "SELECT CAST(x AS INTEGER) AS i, y FROM " + dec + " ORDER BY i, y LIMIT 1",
        "SELECT CAST(x AS INTEGER) AS i, y FROM " + dec + " ORDER BY i, y",
        "SELECT CAST(s AS VARCHAR(3)) AS s3, y FROM " + str + " ORDER BY s3, y LIMIT 1",
        "SELECT CAST(ts AS DATE) AS d, name FROM " + ts + " ORDER BY d DESC, name LIMIT 2",
        "SELECT CAST(ts AS DATE) AS d, name FROM " + ts + " ORDER BY name, d LIMIT 1",
        "SELECT CAST(ts AS TIMESTAMP(0)) AS d, name FROM " + ts + " ORDER BY d, name LIMIT 1"};
    try (PrintWriter w = new PrintWriter("/tmp/probe.txt", "UTF-8");
         Connection c = DriverManager.getConnection("jdbc:calcite:");
         Statement st = c.createStatement()) {
      for (String q : queries) {
        for (String p : new String[] {"", "EXPLAIN PLAN FOR "}) {
          final StringBuilder b = new StringBuilder();
          try (ResultSet r = st.executeQuery(p + q)) {
            while (r.next()) {
              for (int i = 1; i <= r.getMetaData().getColumnCount(); i++) {
                b.append(r.getString(i)).append(' ');
              }
              b.append("; ");
            }
          } catch (Exception e) {
            b.append(e);
          }
          w.println(p.isEmpty() ? "Q " + q.replaceAll("FROM .* ORDER", "FROM .. ORDER") + "\n  -> " + b : b);
        }
      }
    }
  }
}
