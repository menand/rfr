package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.db.Country;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("db")
class CountryFixtureTest {
  @Test
  void closingOneCountryPreservesAnotherWithTheSameCode() {
    String code = UUID.randomUUID().toString();
    String first = "First " + code;
    String second = "Second " + code;
    try (var original = new CountryFixture(code, first)) {
      original.create();
      try (var other = new CountryFixture(code, second)) {
        other.create();
        assertTrue(Country.existsByName(second));
      }
      assertFalse(Country.existsByName(second));
      assertTrue(Country.existsByName(first));
    }
    assertFalse(Country.existsByName(first));
  }
}
