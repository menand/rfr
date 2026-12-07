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
@DisplayName("Подмена лайков в ответе GetFeed")
class FeedLikesPatchTest {
  @Test
  @DisplayName("Подменённое число лайков видно только на своей карточке")
  void patchedLikesStayOnTheirCard(Page page, GqlStubs stubs, @ApiLogin @User TestUser user) {
    int likes = ThreadLocalRandom.current().nextInt(11, 9973);
    stubs.shouldPatchBody("GetFeed",
        "$.data.feed.photos.edges[?(@.node.description == '" + MockPhoto.PARIS.description() + "')].node.likes.total",
        likes);
    MyTravelsPage travels = new MyTravelsPage(page).open();
    travels.card(MockPhoto.PARIS.description())
        .checkThatLikes(likes);
    travels.card(MockPhoto.NEW_YORK.description())
        .checkThatLikes(MockPhoto.NEW_YORK.likes());
  }
}
