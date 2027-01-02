package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.MyTravelsPage;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Частичная подмена ответа GetFeed")
class FeedLikesPatchTest {
  @Test
  @DisplayName("Подмена лайков у Парижа сохраняет число лайков у Нью-Йорка")
  void patchedLikesStayOnTheirCard(Page page, GqlStubs stubs, @ApiLogin @User TestUser user) {
    int likes;
    do {
      likes = ThreadLocalRandom.current().nextInt(11, 9973);
    } while (likes % 10 == 0);
    String path = "$.data.feed.photos.edges[?(@.node.description == '" + MockPhoto.PARIS.description() + "')].node.likes.total";
    stubs.shouldPatchBody("GetFeed", path, likes);
    MyTravelsPage travels = new MyTravelsPage(page).open();
    travels.card(MockPhoto.PARIS.description()).checkThatLikes(likes);
    travels.card(MockPhoto.NEW_YORK.description()).checkThatLikes(MockPhoto.NEW_YORK.likes());
  }
}
