package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.ui.component.PhotoCard;
import java.util.List;
import java.util.regex.Pattern;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class MyTravelsPage {
  public static final String URL = TestConfig.frontUrl() + "/my-travels";
  private final Page page;
  private final Locator onlyMine;
  private final Locator withFriends;
  private final Locator visitedCountries;
  private final Locator countryList;
  private final Locator cards;

  public MyTravelsPage(Page page) {
    this.page = page;
    this.onlyMine = button("Only my travels");
    this.withFriends = button("With friends");
    this.visitedCountries = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName(Pattern.compile("^\\d+ countr(?:y|ies) visited$")));
    this.countryList = page.getByRole(AriaRole.TOOLTIP);
    this.cards = page.getByRole(AriaRole.ARTICLE);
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

  @Step("Выбрать страну {country} из списка посещённых стран")
  public MyTravelsPage filterByCountry(String country) {
    visitedCountries.click();
    countryList.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName(country).setExact(true)).click();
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

  @Step("Проверить количество карточек в ленте ({count})")
  public MyTravelsPage checkThatCardCount(int count) {
    assertThat(cards).hasCount(count);
    return this;
  }

  @Step("Проверить состав ленты по описаниям фото {descriptions}")
  public MyTravelsPage checkThatPhotos(List<String> descriptions) {
    checkThatCardCount(descriptions.size());
    for (String description : descriptions) {
      assertThat(cards.getByText(description, new Locator.GetByTextOptions().setExact(true))).isVisible();
    }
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
