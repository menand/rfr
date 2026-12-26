package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import java.util.regex.Pattern;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoCard {
  private final Locator card;
  private final String description;
  private final Locator ownerMenu;
  private final Locator like;
  private final Locator likesText;

  public PhotoCard(Locator card, String description) {
    this.card = card;
    this.description = description;
    this.ownerMenu = card.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName("Photo actions").setExact(true));
    this.like = card.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName("like").setExact(true));
    this.likesText = card.getByRole(AriaRole.PARAGRAPH)
        .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\d+ likes?$")));
  }

  @Step("Проверить меню владельца у фото «{this.description}»")
  public PhotoCard checkThatOwnerMenuVisible() {
    assertThat(ownerMenu).isVisible();
    return this;
  }

  @Step("Удалить фото {this.description} через меню Photo actions")
  public PhotoCard clickDelete() {
    ownerMenu.click();
    card.page().getByRole(AriaRole.MENUITEM,
        new Page.GetByRoleOptions().setName("Delete").setExact(true)).click();
    return this;
  }

  @Step("Проверить, что у фото {this.description} нет меню Photo actions")
  public PhotoCard checkThatOwnerMenuAbsent() {
    assertAll("Фото " + description + " не найдено в ленте или показывает меню владельца Photo actions",
        () -> assertThat(card).isVisible(),
        () -> assertThat(ownerMenu).hasCount(0));
    return this;
  }

  @Step("Проверить лайки у фото «{this.description}» ({likes})")
  public PhotoCard checkThatLikes(int likes) {
    assertAll("Фото " + description + " не показывает кнопку лайка с числом лайков " + likes,
        () -> assertThat(like).isVisible(),
        () -> assertThat(likesText).hasText(likes + (likes == 1 ? " like" : " likes")));
    return this;
  }
}
