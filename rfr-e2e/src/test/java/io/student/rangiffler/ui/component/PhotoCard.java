package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import java.util.regex.Pattern;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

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
    this.like = card.page().getByRole(AriaRole.BUTTON,
        new com.microsoft.playwright.Page.GetByRoleOptions().setName("like").setExact(true));
    this.likesText = card.getByRole(AriaRole.PARAGRAPH)
        .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\d+ likes?$")));
  }

  @Step("Проверить меню владельца у фото «{this.description}»")
  public PhotoCard checkThatOwnerMenuVisible() {
    assertThat(ownerMenu).isVisible();
    return this;
  }

  @Step("Проверить отсутствие меню владельца у фото «{this.description}»")
  public PhotoCard checkThatOwnerMenuAbsent() {
    assertThat(card).isVisible();
    assertThat(ownerMenu).hasCount(0);
    return this;
  }

  @Step("Проверить лайки у фото «{this.description}» ({likes})")
  public PhotoCard checkThatLikes(String likes) {
    assertThat(like).isVisible();
    assertThat(likesText).hasText(likes);
    return this;
  }
}
