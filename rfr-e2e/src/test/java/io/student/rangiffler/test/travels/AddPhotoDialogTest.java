package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Диалог Add photo")
class AddPhotoDialogTest {
  @Test
  @DisplayName("Save без картинки объявляет ошибку загрузки")
  void saveWithoutImageAnnouncesUploadError(Page page, @ApiLogin @User TestUser user) {
    new MyTravelsPage(page).open()
        .clickAddPhoto()
        .clickSave()
        .checkThatMissingImageAriaSnapshot("Russian Federation");
  }
}
