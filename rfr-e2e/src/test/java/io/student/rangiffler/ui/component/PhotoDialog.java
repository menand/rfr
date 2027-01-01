package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoDialog {
  private final Locator dialog;

  public PhotoDialog(Page page) {
    this.dialog = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Add photo").setExact(true));
  }

  @Step("Сохранить фотографию")
  public PhotoDialog clickSave() {
    dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Save").setExact(true)).click();
    return this;
  }

  @Step("Проверить ARIA-снимок ошибки загрузки фото для страны {country}")
  public PhotoDialog checkThatMissingImageAriaSnapshot(String country) {
    assertAll("Диалог Add photo не сообщает об отсутствии изображения для страны " + country,
        () -> assertThat(dialog).matchesAriaSnapshot("""
            - dialog "Add photo":
              - /children: deep-equal
              - heading "Add photo" [level=2]
              - button "Upload new image"
              - alert: Please upload an image
              - text: Country
              - combobox "Country":
                - img "%1$s"
                - text: %1$s
              - text: Description
              - textbox "Description":
                - /placeholder: About this photo
              - button "Save"
              - button "Close"
            """.formatted(country)),
        () -> assertThat(dialog.getByRole(AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName("Upload new image").setExact(true)))
            .hasAccessibleDescription("Please upload an image"));
    return this;
  }
}
