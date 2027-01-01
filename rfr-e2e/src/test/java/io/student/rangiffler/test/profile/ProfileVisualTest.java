package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.DARK;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.LIGHT;

@UiTest
@DisplayName("Профиль: скриншоты карточки пользователя")
class ProfileVisualTest {
  @Nested
  @Theme(LIGHT)
  class Light extends Screenshots {
  }

  @Nested
  @Theme(DARK)
  class Dark extends Screenshots {
  }

  abstract class Screenshots {
    @Test
    @DisplayName("Профиль совпадает с эталоном")
    void profileMatchesBaseline(Page page, GqlStubs stubs, @User TestUser user) {
      String username = "rfr_traveller";
      var login = new LandingPage(page).open()
          .clickLogin()
          .fillLoginForm(user.username(), user.password());
      stubs.shouldPatchBody("GetUser", "$.data.user.username", username);
      login.clickSignIn()
          .clickProfile()
          .checkThatUsername(username)
          .checkThatLocation("Russian Federation")
          .checkThatScreenshot("profile-" + getClass().getAnnotation(Theme.class).value());
    }
  }
}
