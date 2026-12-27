package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.Country;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
class CountryListTest {
  @Test
  @DisplayName("Список стран профиля совпадает со справочником")
  void matchesDirectory(Page page, @User TestUser user) {
    ProfileLogin.open(page, user).openCountryList()
        .checkThatCountryCount(Country.count());
  }
}
