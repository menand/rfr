package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@UiTest
@DisplayName("My Travels на mock-ленте")
class MyTravelsMockTest {
  @Test
  @DisplayName("Only my travels показывает четыре своих фото из четырёх стран")
  void onlyMyTravelsShowsOwnPhotos(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .checkThatCardCount(4)
        .checkThatVisitedCountries("4 countries visited");
  }

  @Test
  @DisplayName("With friends добавляет три фото друзей из трёх других стран")
  void withFriendsAddsFriendsPhotos(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickWithFriends()
        .checkThatCardCount(7)
        .checkThatVisitedCountries("7 countries visited");
  }

  @Test
  @DisplayName("Возврат к Only my travels убирает фото друзей")
  void onlyMyTravelsHidesFriendsPhotosAgain(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickWithFriends()
        .checkThatCardCount(7)
        .clickOnlyMyTravels()
        .checkThatCardCount(4);
  }

  @Test
  @DisplayName("Фильтр по стране оставляет одну карточку, а сброс возвращает ленту")
  void countryFilterNarrowsFeedUntilReset(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .filterByCountry(MockPhoto.AMSTERDAM.country())
        .checkThatCountryFilter(MockPhoto.AMSTERDAM.country())
        .checkThatCardCount(1)
        .clickResetCountryFilter(MockPhoto.AMSTERDAM.country())
        .checkThatNoCountryFilter(MockPhoto.AMSTERDAM.country())
        .checkThatCardCount(4);
  }

  @Test
  @DisplayName("Меню Photo actions есть только у своих фото")
  void ownerMenuOnlyOnOwnPhotos(Page page, @ApiLogin @User TestUser user) {
    MyTravelsPage travels = new MyTravelsPage(page).open()
        .clickWithFriends()
        .checkThatCardCount(7);
    for (MockPhoto photo : MockPhoto.values()) {
      if (photo.own()) {
        travels.card(photo.description()).checkThatOwnerMenuVisible();
      } else {
        travels.card(photo.description()).checkThatOwnerMenuAbsent();
      }
    }
  }

  @ParameterizedTest
  @EnumSource(MockPhoto.class)
  @DisplayName("Карточка mock-ленты совпадает с ARIA-снимком")
  void cardMatchesAriaSnapshot(MockPhoto photo, Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickWithFriends()
        .card(photo.description())
        .checkThatAriaSnapshot(photo.country(), photo.own(), false, photo.likes());
  }

  @Test
  @DisplayName("Карточка показывает число лайков из mock-ленты")
  void cardShowsMockLikes(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .card(MockPhoto.PARIS.description())
        .checkThatLikes(MockPhoto.PARIS.likes());
  }

  @Test
  @DisplayName("Список посещённых стран открывается диалогом и не меняет имя кнопки")
  void visitedCountriesOpenAsNamedDialog(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickVisitedCountries()
        .checkThatCountriesAriaSnapshot("4 countries visited");
  }
}
