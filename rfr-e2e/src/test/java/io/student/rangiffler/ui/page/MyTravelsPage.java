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
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.function.Executable;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class MyTravelsPage {
  public static final String URL = TestConfig.frontUrl() + "/my-travels";
  private final Page page;
  private final Locator onlyMine;
  private final Locator withFriends;
  private final Locator visitedCountries;
  private final Locator countryList;
  private final Locator cards;
  private final Locator feed;
  private final Locator loader;
  private final Snackbar snackbar;

  public MyTravelsPage(Page page) {
    this.page = page;
    this.onlyMine = button("Only my travels");
    this.withFriends = button("With friends");
    this.visitedCountries = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName(Pattern.compile("^\\d+ countr(?:y|ies) visited$")));
    this.countryList = page.getByRole(AriaRole.DIALOG,
        new Page.GetByRoleOptions().setName("Photos per country").setExact(true));
    this.cards = page.getByRole(AriaRole.ARTICLE);
    this.feed = page.getByTestId("photo-feed");
    this.loader = page.getByRole(AriaRole.PROGRESSBAR,
        new Page.GetByRoleOptions().setName("Loading photos").setExact(true));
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

  @Step("Показать только свои путешествия")
  public MyTravelsPage clickOnlyMyTravels() {
    onlyMine.click();
    return this;
  }

  @Step("Показать путешествия вместе с друзьями")
  public MyTravelsPage clickWithFriends() {
    withFriends.click();
    return this;
  }

  @Step("Открыть диалог добавления фото")
  public PhotoDialog clickAddPhoto() {
    button("Add photo").click();
    return new PhotoDialog(page);
  }

  @Step("Открыть список посещённых стран")
  public MyTravelsPage clickVisitedCountries() {
    visitedCountries.click();
    return this;
  }

  @Step("Проверить ARIA-снимок списка стран у счётчика «{label}»")
  public MyTravelsPage checkThatCountriesAriaSnapshot(String label) {
    assertAll("Счётчик «" + label + "» не открыл диалог со списком стран",
        () -> assertThat(visitedCountries).hasAttribute("aria-haspopup", "dialog"),
        () -> assertThat(visitedCountries).hasText(label),
        () -> assertThat(visitedCountries).matchesAriaSnapshot("""
            - button "%s" [expanded]
            """.formatted(label)),
        () -> assertThat(countryList).matchesAriaSnapshot("""
            - dialog "Photos per country":
              - /children: deep-equal
              - heading "Photos per country" [level=6]
              - list:
                - listitem:
                  - button "United States"
                  - text: "1"
                - listitem:
                  - button "Netherlands"
                  - text: "1"
                - listitem:
                  - button "France"
                  - text: "1"
                - listitem:
                  - button "Russian Federation"
                  - text: "1"
            """));
    return this;
  }

  @Step("Выбрать страну {country} из списка посещённых стран")
  public MyTravelsPage filterByCountry(String country) {
    visitedCountries.press("ArrowDown");
    countryList.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName(country).setExact(true)).press("Enter");
    return this;
  }

  @Step("Сбросить фильтр по стране {country}")
  public MyTravelsPage clickResetCountryFilter(String country) {
    countryFilter(country).getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName("Reset country filter").setExact(true)).click();
    return this;
  }

  @Step("Найти карточку с описанием «{description}»")
  public PhotoCard card(String description) {
    Locator exactDescription = page.getByText(description, new Page.GetByTextOptions().setExact(true));
    return new PhotoCard(cards.filter(new Locator.FilterOptions().setHas(exactDescription)), description);
  }

  @Step("Проверить индикатор загрузки фотографий")
  public MyTravelsPage checkThatLoaderShown() {
    assertThat(loader).isVisible();
    return this;
  }

  @Step("Проверить, что индикатор загрузки фотографий исчез")
  public MyTravelsPage checkThatLoaderHidden() {
    assertThat(loader).hasCount(0);
    return this;
  }

  @Step("Проверить количество карточек в ленте ({count})")
  public MyTravelsPage checkThatCardCount(int count) {
    assertThat(cards).hasCount(count);
    return this;
  }

  @Step("Проверить состав ленты по описаниям фото {descriptions}")
  public MyTravelsPage checkThatPhotos(List<String> descriptions) {
    assertAll("Состав ленты не соответствует описаниям " + descriptions,
        Stream.concat(
            Stream.<Executable>of(() -> checkThatCardCount(descriptions.size())),
            descriptions.stream().map(description -> () ->
                assertThat(cards.getByText(description, new Locator.GetByTextOptions().setExact(true))).isVisible())
        ));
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

  @Step("Проверить текст счётчика посещённых стран «{text}»")
  public MyTravelsPage checkThatVisitedCountries(String text) {
    assertThat(visitedCountries).hasText(text);
    return this;
  }

  @Step("Проверить фильтр по стране {country}")
  public MyTravelsPage checkThatCountryFilter(String country) {
    assertThat(countryFilter(country)).hasText(country);
    return this;
  }

  @Step("Проверить отсутствие фильтра по стране {country}")
  public MyTravelsPage checkThatNoCountryFilter(String country) {
    assertThat(countryFilter(country)).hasCount(0);
    return this;
  }

  private Locator countryFilter(String country) {
    return button("Country filter: " + country);
  }

  private Locator button(String name) {
    return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(name).setExact(true));
  }
}
