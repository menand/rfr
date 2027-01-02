package io.student.rangiffler.data.db;

import io.student.rangiffler.domain.Authority;
import org.springframework.jdbc.core.simple.JdbcClient;

public record AuthorityGrant(String username, Authority authority) implements Row {
  @Override
  public void create() {
    Jdbc.requireOneRow(statement("create").update(), authority + " for " + username);
  }

  @Override
  public void delete() {
    statement("delete").update();
  }

  @Override
  public boolean exists() {
    return statement("count").query(Long.class).single() > 0;
  }

  private JdbcClient.StatementSpec statement(String action) {
    return Jdbc.client(Databases.AUTH).sql(Jdbc.sql("auth/" + action + "-authority.sql"))
        .param("username", username)
        .param("authority", authority.toString());
  }
}
