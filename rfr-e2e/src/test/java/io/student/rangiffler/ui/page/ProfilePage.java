package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.Snackbar;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import java.nio.file.Path;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class ProfilePage {
  public static final String URL = TestConfig.frontUrl() + "/profile";
  private final Page page;
  private final Locator usernameInput;
  private final Locator firstNameInput;
  private final Locator surnameInput;
  private final Locator location;
  private final Locator countryOptions;
  private final Locator avatarInput;
  private final Locator avatar;
  private final Locator save;
  private final Locator reset;
  private final Snackbar snackbar;

  public ProfilePage(Page page) {
    this.page = page;
    this.snackbar = new Snackbar(page);
    this.usernameInput = page.getByLabel("Username", new Page.GetByLabelOptions().setExact(true));
    this.firstNameInput = page.getByLabel("First Name", new Page.GetByLabelOptions().setExact(true));
    this.surnameInput = page.getByLabel("Surname", new Page.GetByLabelOptions().setExact(true));
    this.location = page.getByRole(AriaRole.COMBOBOX,
        new Page.GetByRoleOptions().setName("Location").setExact(true));
    this.countryOptions = page.getByRole(AriaRole.OPTION);
    this.avatarInput = page.getByLabel("Update avatar", new Page.GetByLabelOptions().setExact(true));
    this.avatar = page.getByRole(AriaRole.MAIN).getByRole(AriaRole.IMG,
        new Locator.GetByRoleOptions().setName("").setExact(true));
    this.save = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Save").setExact(true));
    this.reset = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Reset").setExact(true));
  }

  @Step("Открыть профиль")
  public ProfilePage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Перезагрузить страницу профиля")
  public ProfilePage reload() {
    page.reload();
    return this;
  }

  @Step("Заполнить First Name: {value}")
  public ProfilePage fillFirstName(String value) {
    firstNameInput.fill(value);
    return this;
  }

  @Step("Заполнить Surname: {value}")
  public ProfilePage fillSurname(String value) {
    surnameInput.fill(value);
    return this;
  }

  @Step("Раскрыть список стран")
  public ProfilePage openCountryList() {
    location.click();
    return this;
  }

  @Step("Выбрать страну: {countryName}")
  public ProfilePage selectLocation(String countryName) {
    openCountryList();
    countryOption(countryName).click();
    return this;
  }

  @Step("Проверить страну в списке: {countryName}")
  public ProfilePage checkThatCountryListed(String countryName) {
    assertThat(countryOption(countryName)).isVisible();
    return this;
  }

  @Step("Проверить количество стран в списке: {count}")
  public ProfilePage checkThatCountryCount(int count) {
    assertThat(countryOptions).hasCount(count);
    return this;
  }

  private Locator countryOption(String countryName) {
    return countryOptions.filter(new Locator.FilterOptions().setHas(page.getByRole(AriaRole.IMG,
        new Page.GetByRoleOptions().setName(countryName).setExact(true))));
  }

  @Step("Загрузить аватар: {file}")
  public ProfilePage uploadAvatar(Path file) {
    avatarInput.setInputFiles(file);
    return this;
  }

  @Step("Нажать Save")
  public ProfilePage clickSave() {
    save.click();
    return this;
  }

  @Step("Проверить, что профиль обновлён")
  public ProfilePage checkThatProfileUpdated() {
    snackbar.checkThatShown(Notification.PROFILE_UPDATED);
    return this;
  }

  @Step("Нажать Reset")
  public ProfilePage clickReset() {
    reset.click();
    return this;
  }

  @Step("Проверить имя пользователя в профиле: {username}")
  public ProfilePage checkThatUsername(String username) {
    assertThat(usernameInput).hasValue(username);
    return this;
  }

  @Step("Проверить First Name: {value}")
  public ProfilePage checkThatFirstName(String value) {
    assertThat(firstNameInput).hasValue(value);
    return this;
  }

  @Step("Проверить Surname: {value}")
  public ProfilePage checkThatSurname(String value) {
    assertThat(surnameInput).hasValue(value);
    return this;
  }

  @Step("Проверить выбранную страну: {countryName}")
  public ProfilePage checkThatLocation(String countryName) {
    assertThat(location).hasText(countryName);
    return this;
  }

  @Step("Проверить скриншот профиля по эталону {name}")
  public ProfilePage checkThatScreenshot(String name) {
    Locator card = page.getByTestId("profile-card");
    card.getByRole(AriaRole.IMG).all().forEach(image -> assertThat(image).hasJSProperty("complete", true));
    new ScreenshotAssertions(BaselineStore.current()).assertMatches(name, card.screenshot(
        new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
    return this;
  }

  @Step("Проверить аватар: {dataUrl}")
  public ProfilePage checkThatAvatar(String dataUrl) {
    assertThat(avatar).hasAttribute("src", dataUrl);
    return this;
  }
}
