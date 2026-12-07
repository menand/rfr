package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.MyTravelsPage;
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
    void cardMatchesBaseline(Page page, @ApiLogin @User TestUser user) {
      card(page, "travels-card-paris-light");
    }

    @Test
    @DisplayName("Лента своих фото совпадает с эталоном")
    void feedMatchesBaseline(Page page, @ApiLogin @User TestUser user) {
      feed(page, "travels-feed-only-mine-light");
    }
  }

  @Nested
  @Theme(Theme.Mode.DARK)
  @DisplayName("Тёмная тема")
  class Dark {
    @Test
    @DisplayName("Карточка фото совпадает с эталоном")
    void cardMatchesBaseline(Page page, @ApiLogin @User TestUser user) {
      card(page, "travels-card-paris-dark");
    }

    @Test
    @DisplayName("Лента своих фото совпадает с эталоном")
    void feedMatchesBaseline(Page page, @ApiLogin @User TestUser user) {
      feed(page, "travels-feed-only-mine-dark");
    }
  }

  private void card(Page page, String baseline) {
    new MyTravelsPage(page).open()
        .card(MockPhoto.PARIS.description())
        .checkThatScreenshot(baseline);
  }

  private void feed(Page page, String baseline) {
    new MyTravelsPage(page).open()
        .checkThatCardCount(4)
        .checkThatCardsScreenshot(baseline);
  }
}
