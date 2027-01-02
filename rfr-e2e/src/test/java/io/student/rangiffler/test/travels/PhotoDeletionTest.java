package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.qameta.allure.Link;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.ui.page.MyTravelsPage;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Удаление фото")
class PhotoDeletionTest {
  @Test
  @Tag("known-issue")
  @Link(name = "Сохранение удаления фото · #11", url = "https://github.com/menand/rfr/issues/11")
  @DisplayName("После удаления и перезагрузки в ленте на одно фото меньше")
  void deletedPhotoDisappearsAfterReload(Page page, @ApiLogin @User TestUser user) {
    MyTravelsPage travels = new MyTravelsPage(page).open()
        .checkThatCardCount(4);
    travels.card(MockPhoto.AMSTERDAM.description())
        .clickDelete();
    travels.checkThatNotification(Notification.PHOTO_DELETED);
    new AwaitedGqlOperation(page, "GetFeed", travels::reload).await();
    travels.checkThatPhotos(List.of(MockPhoto.PARIS.description(), MockPhoto.SAINT_PETERSBURG.description(),
        MockPhoto.NEW_YORK.description()));
  }
}
