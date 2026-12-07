package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.PhotoCard;
import io.student.rangiffler.ui.component.PhotoDialog;
import io.student.rangiffler.ui.component.Snackbar;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import java.util.regex.Pattern;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class MyTravelsPage {
  public static final String URL = TestConfig.frontUrl() + "/my-travels";
  private final Page page;
  private final Locator onlyMine;
  private final Locator withFriends;
  private final Locator visitedCountries;
  private final Locator countries;
  private final Locator cards;
  private final Locator feed;
  private final Locator addPhoto;
  private final Snackbar snackbar;

  public MyTravelsPage(Page page) {
    this.page = page;
    this.onlyMine = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Only my travels").setExact(true));
    this.withFriends = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("With friends").setExact(true));
    this.visitedCountries = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName(Pattern.compile("^\\d+ countr(y|ies) visited$")));
    this.countries = page.getByRole(AriaRole.DIALOG,
        new Page.GetByRoleOptions().setName("Photos per country").setExact(true));
    this.cards = page.getByRole(AriaRole.ARTICLE);
    this.feed = page.getByTestId("photo-feed");
    this.addPhoto = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Add photo").setExact(true));
    this.snackbar = new Snackbar(page);
  }

  @Step("Открыть страницу My travels")
  public MyTravelsPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Перезагрузить страницу My travels")
  public MyTravelsPage reload() {
    page.reload();
    return new MyTravelsPage(page);
  }

  @Step("Проверить уведомление на странице My travels: {notification}")
  public MyTravelsPage checkThatNotification(Notification notification) {
    snackbar.checkThatShown(notification);
    return this;
  }

  @Step("Выбрать Only my travels")
  public MyTravelsPage clickOnlyMyTravels() {
    onlyMine.click();
    return this;
  }

  @Step("Выбрать With friends")
  public MyTravelsPage clickWithFriends() {
    withFriends.click();
    return this;
  }

  @Step("Открыть список посещённых стран")
  public MyTravelsPage clickVisitedCountries() {
    visitedCountries.click();
    return this;
  }

  @Step("Нажать Add photo")
  public PhotoDialog clickAddPhoto() {
    addPhoto.click();
    return new PhotoDialog(page);
  }

  @Step("Проверить ARIA-снимок открытого списка стран: {label}")
  public MyTravelsPage checkThatCountriesAriaSnapshot(String label) {
    assertAll("Открытый список стран не называет кнопку " + label + " или не показан как диалог Photos per country",
        () -> assertThat(page.getByRole(AriaRole.MAIN)).matchesAriaSnapshot("""
            - button "%s" [expanded]
            """.formatted(label)),
        () -> assertThat(countries).matchesAriaSnapshot("""
            - dialog "Photos per country":
              - heading "Photos per country" [level=6]
              - list
            """));
    return this;
  }

  @Step("Отфильтровать ленту по стране {country}")
  public MyTravelsPage filterByCountry(String country) {
    visitedCountries.click();
    countries.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName(country).setExact(true)).click();
    return this;
  }

  @Step("Сбросить фильтр по стране {country}")
  public MyTravelsPage clickResetCountryFilter(String country) {
    countryFilter(country).getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName("Reset country filter").setExact(true)).click();
    return this;
  }

  public PhotoCard card(String description) {
    return new PhotoCard(cards.filter(new Locator.FilterOptions().setHasText(description)), description);
  }

  @Step("Проверить, что в ленте {count} карточек")
  public MyTravelsPage checkThatCardCount(int count) {
    assertThat(cards).hasCount(count);
    return this;
  }

  @Step("Проверить скриншот ленты по эталону {name}")
  public MyTravelsPage checkThatCardsScreenshot(String name) {
    assertThat(feed).hasAttribute("aria-busy", "false");
    feed.getByRole(AriaRole.IMG).all().forEach(image -> assertThat(image).hasJSProperty("complete", true));
    new ScreenshotAssertions(BaselineStore.current()).assertMatches(name, feed.screenshot(
        new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
    return this;
  }

  @Step("Проверить счётчик стран: {text}")
  public MyTravelsPage checkThatVisitedCountries(String text) {
    assertThat(visitedCountries).hasText(text);
    return this;
  }

  @Step("Проверить, что лента отфильтрована по стране {country}")
  public MyTravelsPage checkThatCountryFilter(String country) {
    assertThat(countryFilter(country)).isVisible();
    return this;
  }

  @Step("Проверить, что фильтра по стране {country} нет")
  public MyTravelsPage checkThatNoCountryFilter(String country) {
    assertThat(countryFilter(country)).hasCount(0);
    return this;
  }

  private Locator countryFilter(String country) {
    return page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Country filter: " + country).setExact(true));
  }
}
