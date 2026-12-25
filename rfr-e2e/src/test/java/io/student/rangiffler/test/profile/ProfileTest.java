package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.ProfilePage;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Профиль пользователя")
class ProfileTest {
  @Test
  @DisplayName("Имя сохраняется после перезагрузки")
  void firstNameSurvivesReload(Page page, @User TestUser user) {
    String firstName = "Alice-" + UUID.randomUUID();

    openProfile(page, user)
        .fillFirstName(firstName)
        .clickSave()
        .checkThatProfileUpdated()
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
        .checkThatProfileUpdated()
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
        .checkThatProfileUpdated()
        .reload()
        .checkThatLocation(countryName);
  }

  @Test
  @DisplayName("Аватар сохраняется после перезагрузки")
  void avatarSurvivesReload(Page page, @User TestUser user) throws URISyntaxException, IOException {
    Path avatar = Path.of(ProfileTest.class.getResource("/img/avatar.png").toURI());
    String avatarDataUrl = dataUrl(avatar);

    openProfile(page, user)
        .uploadAvatar(avatar)
        .checkThatAvatar(avatarDataUrl)
        .clickSave()
        .checkThatProfileUpdated()
        .reload()
        .checkThatAvatar(avatarDataUrl);
  }

  @Test
  @DisplayName("Reset восстанавливает сохранённые значения профиля")
  void resetRestoresSavedValues(Page page, @User TestUser user) throws URISyntaxException, IOException {
    String savedName = "Alice-" + UUID.randomUUID();
    String savedSurname = "Martin-" + UUID.randomUUID();
    String changedName = "Changed-" + UUID.randomUUID();
    String changedSurname = "Changed-" + UUID.randomUUID();
    Path savedAvatar = Path.of(ProfileTest.class.getResource("/img/avatar.png").toURI());
    Path changedAvatar = Path.of(ProfileTest.class.getResource("/img/avatar-reset.png").toURI());
    String savedAvatarDataUrl = dataUrl(savedAvatar);
    String changedAvatarDataUrl = dataUrl(changedAvatar);

    openProfile(page, user)
        .fillFirstName(savedName)
        .fillSurname(savedSurname)
        .selectLocation("France")
        .uploadAvatar(savedAvatar)
        .clickSave()
        .checkThatProfileUpdated()
        .reload()
        .checkThatFirstName(savedName)
        .checkThatSurname(savedSurname)
        .checkThatLocation("France")
        .checkThatAvatar(savedAvatarDataUrl)
        .fillFirstName(changedName)
        .fillSurname(changedSurname)
        .selectLocation("Germany")
        .uploadAvatar(changedAvatar)
        .checkThatAvatar(changedAvatarDataUrl)
        .clickReset()
        .checkThatFirstName(savedName)
        .checkThatSurname(savedSurname)
        .checkThatLocation("France")
        .checkThatAvatar(savedAvatarDataUrl);
  }

  private String dataUrl(Path file) throws IOException {
    return "data:image/png;base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(file));
  }

  private ProfilePage openProfile(Page page, TestUser user) {
    return new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .clickProfile();
  }
}
