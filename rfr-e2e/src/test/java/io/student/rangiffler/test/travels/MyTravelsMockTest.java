package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.ui.component.PhotoCard;
import io.student.rangiffler.ui.page.MyTravelsPage;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@UiTest
@DisplayName("My Travels — проверки UI на mock-ленте")
class MyTravelsMockTest {
  private static final List<String> OWN_PHOTOS = Stream.of(MockPhoto.values())
      .filter(MockPhoto::own).map(MockPhoto::description).toList();
  private static final List<String> ALL_PHOTOS = Stream.of(MockPhoto.values())
      .map(MockPhoto::description).toList();

  @Test
  @DisplayName("Пока GetFeed удержан, видны заглушки, после ответа — свои фотографии")
  void feedShowsLoaderUntilPhotosArrive(Page page, GqlStubs stubs, @ApiLogin @User TestUser user) {
    HeldOperation held = stubs.hold("GetFeed");
    MyTravelsPage travels;
    try {
      travels = new MyTravelsPage(page).open();
      travels.checkThatLoaderShown().checkThatCardCount(0);
    } finally {
      held.release();
    }
    travels.checkThatLoaderHidden().checkThatPhotos(OWN_PHOTOS);
  }

  @Test
  @DisplayName("После входа видны свои четыре фото и четыре страны")
  void onlyMyTravelsShowsOwnPhotos(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .checkThatPhotos(OWN_PHOTOS)
        .checkThatVisitedCountries("4 countries visited");
  }

  @Test
  @DisplayName("With friends добавляет фото и страны друзей")
  void withFriendsAddsFriendsPhotos(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickWithFriends()
        .checkThatPhotos(ALL_PHOTOS)
        .checkThatVisitedCountries("7 countries visited");
  }

  @Test
  @DisplayName("Only my travels снова скрывает фото друзей")
  void onlyMyTravelsHidesFriendsPhotosAgain(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickWithFriends()
        .checkThatPhotos(ALL_PHOTOS)
        .clickOnlyMyTravels()
        .checkThatPhotos(OWN_PHOTOS)
        .checkThatVisitedCountries("4 countries visited");
  }

  @Test
  @DisplayName("Счётчик посещённых стран открывает именованный диалог")
  void visitedCountriesOpenAsNamedDialog(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickVisitedCountries()
        .checkThatCountriesAriaSnapshot("4 countries visited");
  }

  @Test
  @DisplayName("Фильтр оставляет фото из Нидерландов до сброса")
  void countryFilterNarrowsFeedUntilReset(Page page, @ApiLogin @User TestUser user) {
    String country = MockPhoto.AMSTERDAM.country();
    new MyTravelsPage(page).open()
        .checkThatPhotos(OWN_PHOTOS)
        .filterByCountry(country)
        .checkThatCountryFilter(country)
        .checkThatPhotos(List.of(MockPhoto.AMSTERDAM.description()))
        .clickResetCountryFilter(country)
        .checkThatNoCountryFilter(country)
        .checkThatPhotos(OWN_PHOTOS);
  }

  @Test
  @DisplayName("Меню Photo actions доступно только у своих фото")
  void ownerMenuOnlyOnOwnPhotos(Page page, @ApiLogin @User TestUser user) {
    MyTravelsPage travels = new MyTravelsPage(page).open()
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
  @DisplayName("У фото Парижа отображаются два лайка из мока")
  void cardShowsMockLikes(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickWithFriends()
        .checkThatCardCount(7)
        .card(MockPhoto.PARIS.description())
        .checkThatLikes(MockPhoto.PARIS.likes());
  }
}
