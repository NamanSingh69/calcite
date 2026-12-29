package org.apache.calcite.test;

import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

class ProbeTest {
  @Test void probe() throws Exception {
    final String[] queries = {
        "SELECT CAST(\"s\" AS VARCHAR(3)) AS s3, \"y\" FROM \"p\".\"rows\" ORDER BY s3, \"y\" LIMIT 1",
        "SELECT CAST(CAST(\"s\" AS VARCHAR(3)) AS VARCHAR) AS c, \"y\" FROM \"p\".\"rows\"",
        "SELECT CAST(CAST(CAST(\"s\" AS VARCHAR) AS VARCHAR(3)) AS VARCHAR) AS c, \"y\" FROM \"p\".\"rows\"",
        "SELECT CAST(CAST(\"s\" AS VARCHAR(3)) AS VARCHAR(4)) AS c, \"y\" FROM \"p\".\"rows\"",
        "SELECT \"y\" FROM \"p\".\"rows\" WHERE CAST(CAST(\"s\" AS VARCHAR(3)) AS VARCHAR) = 'abc'",
        "SELECT CAST(CAST(x AS VARCHAR(3)) AS VARCHAR) AS c FROM (SELECT CAST(v AS VARCHAR) AS x FROM (VALUES ('abcdef')) AS t(v))",
        "SELECT CAST(CAST(x AS VARCHAR(3)) AS VARCHAR(6)) AS c FROM (SELECT v || 'x' AS x FROM (VALUES ('abcdef')) AS t(v))"};
    try (PrintWriter w = new PrintWriter("/tmp/probe.txt", "UTF-8");
         Connection c = DriverManager.getConnection("jdbc:calcite:");
         Statement st = c.createStatement()) {
      c.unwrap(org.apache.calcite.jdbc.CalciteConnection.class).getRootSchema()
          .add("p", new org.apache.calcite.adapter.java.ReflectiveSchema(new P()));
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

  /** Schema. */
  public static class P {
    public final R[] rows = {new R("abcd", 2), new R("abce", 1), new R("b", 0)};
  }

  /** Row. */
  public static class R {
    public final String s;
    public final int y;

    R(String s, int y) {
      this.s = s;
      this.y = y;
    }
  }
}
