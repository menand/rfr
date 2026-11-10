package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("My Travels: скриншоты mock-ленты")
class MyTravelsVisualTest {
  @Nested
  @Theme(Theme.Mode.LIGHT)
  @DisplayName("Светлая тема")
  class Light {
    @Test
    @DisplayName("Карточка фото совпадает с эталоном")
    void cardMatchesBaseline(Page page, @User TestUser user) {
      card(page, user, "travels-card-paris-light");
    }

    @Test
    @DisplayName("Лента своих фото совпадает с эталоном")
    void feedMatchesBaseline(Page page, @User TestUser user) {
      feed(page, user, "travels-feed-only-mine-light");
    }
  }

  @Nested
  @Theme(Theme.Mode.DARK)
  @DisplayName("Тёмная тема")
  class Dark {
    @Test
    @DisplayName("Карточка фото совпадает с эталоном")
    void cardMatchesBaseline(Page page, @User TestUser user) {
      card(page, user, "travels-card-paris-light");
    }

    @Test
    @DisplayName("Лента своих фото совпадает с эталоном")
    void feedMatchesBaseline(Page page, @User TestUser user) {
      feed(page, user, "travels-feed-only-mine-dark");
    }
  }

  private void card(Page page, TestUser user, String baseline) {
    TravelsLogin.open(page, user)
        .card(MockPhoto.PARIS.description())
        .checkThatScreenshot(baseline);
  }

  private void feed(Page page, TestUser user, String baseline) {
    TravelsLogin.open(page, user)
        .checkThatCardCount(4)
        .checkThatCardsScreenshot(baseline);
  }
}
