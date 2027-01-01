package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.TemporaryCountry;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;

@UiTest
class CountryListUpdateTest {
  @Test
  @ResourceLock(value = "rangiffler-api.country", mode = ResourceAccessMode.READ_WRITE)
  @DisplayName("Новая страна справочника появляется в списке профиля")
  void showsTemporaryCountry(Page page, @User TestUser user, @TemporaryCountry String country) {
    ProfileLogin.open(page, user).openCountryList()
        .checkThatCountryListed(country);
  }
}
