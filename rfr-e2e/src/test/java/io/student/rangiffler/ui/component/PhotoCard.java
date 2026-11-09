package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoCard {
  private final Locator card;
  private final String description;

  public PhotoCard(Locator card, String description) {
    this.card = card;
    this.description = description;
  }

  @Step("Проверить, что у фото {this.description} есть меню Photo actions")
  public PhotoCard checkThatOwnerMenuVisible() {
    assertThat(actions()).isVisible();
    return this;
  }

  @Step("Удалить фото {this.description} через меню Photo actions")
  public PhotoCard clickDelete() {
    actions().click();
    card.page().getByRole(AriaRole.MENUITEM,
        new Page.GetByRoleOptions().setName("Delete").setExact(true)).click();
    return this;
  }

  @Step("Проверить, что у фото {this.description} нет меню Photo actions")
  public PhotoCard checkThatOwnerMenuAbsent() {
    assertAll("Фото " + description + " не найдено в ленте или показывает меню владельца Photo actions",
        () -> assertThat(card).isVisible(),
        () -> assertThat(actions()).hasCount(0));
    return this;
  }

  @Step("Проверить лайки фото {this.description}: {likes}")
  public PhotoCard checkThatLikes(int likes) {
    assertAll("Фото " + description + " не показывает кнопку лайка с числом лайков " + likes,
        () -> assertThat(card.getByRole(AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName("like").setExact(true))).isVisible(),
        () -> assertThat(card.getByText(likes + (likes == 1 ? " like" : " likes"),
            new Locator.GetByTextOptions().setExact(true))).isVisible());
    return this;
  }

  private Locator actions() {
    return card.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName("Photo actions").setExact(true));
  }
}
