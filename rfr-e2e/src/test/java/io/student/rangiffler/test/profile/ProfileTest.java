package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.ProfilePage;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UsePlaywright
@DisplayName("Профиль пользователя")
class ProfileTest {
  @Test
  @DisplayName("Имя сохраняется после перезагрузки")
  void firstNameSurvivesReload(Page page, @User TestUser user) {
    String firstName = "Alice-" + UUID.randomUUID();

    openProfile(page, user)
        .fillFirstName(firstName)
        .clickSave()
        .reload()
        .checkThatFirstName(firstName);
  }

  @Test
  @DisplayName("Фамилия сохраняется после перезагрузки")
  void surnameSurvivesReload(Page page, @User TestUser user) {
    String surname = "Martin-" + UUID.randomUUID();

    openProfile(page, user)
        .fillSurname(surname)
        .clickSave()
        .reload()
        .checkThatSurname(surname);
  }

  @Test
  @DisplayName("Новая страна сохраняется после перезагрузки")
  void locationChangeSurvivesReload(Page page, @User TestUser user) {
    String countryName = "France";

    openProfile(page, user)
        .selectLocation(countryName)
        .clickSave()
        .reload()
        .checkThatLocation(countryName);
  }

  @Test
  @DisplayName("Аватар сохраняется после перезагрузки")
  void avatarSurvivesReload(Page page, @User TestUser user) throws URISyntaxException {
    Path avatar = Path.of(ProfileTest.class.getResource("/img/avatar.png").toURI());

    openProfile(page, user)
        .uploadAvatar(avatar)
        .checkThatAvatarUploaded()
        .clickSave()
        .reload()
        .checkThatAvatarUploaded();
  }

  @Test
  @DisplayName("Reset восстанавливает сохранённое имя")
  void resetRestoresSavedValues(Page page, @User TestUser user) {
    String savedName = "Alice-" + UUID.randomUUID();
    String unsavedName = "Changed-" + UUID.randomUUID();

    openProfile(page, user)
        .fillFirstName(savedName)
        .clickSave()
        .reload()
        .checkThatFirstName(savedName)
        .fillFirstName(unsavedName)
        .clickReset()
        .checkThatFirstName(savedName);
  }

  private ProfilePage openProfile(Page page, TestUser user) {
    return new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .clickProfile();
  }
}
