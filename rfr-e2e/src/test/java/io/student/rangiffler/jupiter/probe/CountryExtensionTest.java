package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.db.Country;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.TemporaryCountry;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("engine-probe")
@Tag("db")
class CountryExtensionTest {
  @Test
  void removesCountryAfterFailure() {
    var results = Probes.run(Failing.class);
    assertEquals("failed before UI check", Probes.failure(results).getMessage());
    String name = Probes.requiredEntry(Probes.entries(results), "country");
    assertFalse(Country.existsByName(name));
  }

  @ProbeTarget
  static class Failing {
    @Test
    void fails(@TemporaryCountry String country, TestReporter reporter) {
      assertTrue(Country.existsByName(country));
      reporter.publishEntry("country", country);
      throw new IllegalStateException("failed before UI check");
    }
  }
}
