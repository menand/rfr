package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.DARK;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.LIGHT;

@UiTest
@DisplayName("My Travels: скриншоты mock-ленты")
class MyTravelsVisualTest {
  @Nested
  @Theme(LIGHT)
  class Light extends Screenshots {
  }

  @Nested
  @Theme(DARK)
  class Dark extends Screenshots {
  }

  abstract class Screenshots {
    private final Theme.Mode theme = getClass().getAnnotation(Theme.class).value();

    @Test
    @DisplayName("Карточка фото совпадает с эталоном")
    void cardMatchesBaseline(Page page, @ApiLogin @User TestUser user) {
      new MyTravelsPage(page).open()
          .card(MockPhoto.PARIS.description())
          .checkThatScreenshot("travels-card-paris-" + theme);
    }

    @Test
    @DisplayName("Лента своих фото совпадает с эталоном")
    void feedMatchesBaseline(Page page, @ApiLogin @User TestUser user) {
      new MyTravelsPage(page).open()
          .checkThatCardCount(4)
          .checkThatCardsScreenshot("travels-feed-only-mine-" + theme);
    }
  }
}
