package io.student.rangiffler.data.db;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

public final class Country {
  private final String id = UUID.randomUUID().toString();
  private final String code;
  private final String name;

  public Country(String code, String name) {
    this.code = code;
    this.name = name;
  }

  public void create() {
    Jdbc.requireOneRow(statement("api/create-country.sql").param("name", name).update(), "country " + code);
  }

  public void delete() {
    statement("api/delete-country.sql").update();
  }

  public static int count() {
    return Jdbc.client(Databases.API).sql(Jdbc.sql("api/count-countries.sql")).query(Integer.class).single();
  }

  public static boolean existsByName(String name) {
    return Jdbc.client(Databases.API).sql(Jdbc.sql("api/count-country-by-name.sql"))
        .param("name", name).query(Integer.class).single() > 0;
  }

  private JdbcClient.StatementSpec statement(String path) {
    return Jdbc.client(Databases.API).sql(Jdbc.sql(path)).param("id", id).param("code", code);
  }
}
