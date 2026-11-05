package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Удаление фото")
class PhotoDeletionTest {
  @Test
  @Disabled("Не реализовано в rfr-api")
  @DisplayName("После удаления и перезагрузки в ленте на одно фото меньше")
  void deletedPhotoDisappearsAfterReload(Page page, @User TestUser user) throws InterruptedException {
    MyTravelsPage travels = TravelsLogin.open(page, user)
        .checkThatCardCount(4);
    travels.card(MockPhoto.AMSTERDAM.description())
        .clickDelete();
    travels.checkThatNotification(Notification.PHOTO_DELETED);
    new AwaitedGqlOperation(page, "GetFeed", travels::reload).await();
    travels.checkThatCardCount(3);
  }
}
