package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.component.PhotoCard;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("My Travels — проверки UI на mock-ленте")
class MyTravelsMockTest {
  @Test
  @DisplayName("После входа видны свои четыре фото и четыре страны")
  void onlyMyTravelsShowsOwnPhotos(Page page, @User TestUser user) {
    TravelsLogin.open(page, user)
        .checkThatCardCount(4)
        .checkThatVisitedCountries("4 countries visited");
  }

  @Test
  @DisplayName("With friends добавляет фото и страны друзей")
  void withFriendsAddsFriendsPhotos(Page page, @User TestUser user) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .checkThatCardCount(7)
        .checkThatVisitedCountries("7 countries visited");
  }

  @Test
  @DisplayName("Only my travels снова скрывает фото друзей")
  void onlyMyTravelsHidesFriendsPhotosAgain(Page page, @User TestUser user) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .checkThatCardCount(7)
        .clickOnlyMyTravels()
        .checkThatCardCount(4)
        .checkThatVisitedCountries("4 countries visited");
  }

  @Test
  @DisplayName("Фильтр оставляет фото из Нидерландов до сброса")
  void countryFilterNarrowsFeedUntilReset(Page page, @User TestUser user) {
    String country = MockPhoto.AMSTERDAM.country();
    MyTravelsPage travels = TravelsLogin.open(page, user)
        .checkThatCardCount(4)
        .filterByCountry(country)
        .checkThatCountryFilter(country)
        .checkThatCardCount(1);
    travels.card(MockPhoto.AMSTERDAM.description()).checkThatOwnerMenuVisible();
    travels.clickResetCountryFilter(country)
        .checkThatNoCountryFilter(country)
        .checkThatCardCount(4);
  }

  @Test
  @DisplayName("Меню Photo actions доступно только у своих фото")
  void ownerMenuOnlyOnOwnPhotos(Page page, @User TestUser user) {
    MyTravelsPage travels = TravelsLogin.open(page, user)
        .clickWithFriends()
        .checkThatCardCount(7);
    for (MockPhoto photo : MockPhoto.values()) {
      PhotoCard card = travels.card(photo.description());
      if (photo.own()) {
        card.checkThatOwnerMenuVisible();
      } else {
        card.checkThatOwnerMenuAbsent();
      }
    }
  }

  @Test
  @DisplayName("У фото Парижа отображаются два лайка из мока")
  void cardShowsMockLikes(Page page, @User TestUser user) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .checkThatCardCount(7)
        .card(MockPhoto.PARIS.description())
        .checkThatLikes("2 likes");
  }
}
