package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.data.db.Country;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.ProfilePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;

@UiTest
class CountryListTest {
  @Test
  @ResourceLock(value = "rangiffler-api.country", mode = ResourceAccessMode.READ)
  @DisplayName("Список стран профиля совпадает со справочником")
  void matchesDirectory(Page page, @ApiLogin @User TestUser user) {
    new ProfilePage(page).open().openCountryList()
        .checkThatCountryCount(Country.count());
  }
}
