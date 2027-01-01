package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.db.Country;

public final class CountryFixture implements AutoCloseable {
  private final Country country;

  public CountryFixture(String code, String name) {
    country = new Country(code, name);
  }

  public void create() {
    country.create();
  }

  @Override
  public void close() {
    country.delete();
  }
}
