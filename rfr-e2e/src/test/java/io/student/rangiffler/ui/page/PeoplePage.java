package io.student.rangiffler.ui.page;

import com.google.gson.JsonParser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import java.util.List;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class PeoplePage {
  public static final String URL = TestConfig.frontUrl() + "/people";
  private final Page page;
  private final Locator friends;
  private final Locator allPeople;
  private final Locator incomeInvitations;
  private final Locator outcomeInvitations;
  private final Locator emptyState;
  private final Locator search;
  private final Locator rows;

  public PeoplePage(Page page) {
    this.page = page;
    this.friends = page.getByRole(AriaRole.TAB,
        new Page.GetByRoleOptions().setName("Friends").setExact(true));
    this.allPeople = page.getByRole(AriaRole.TAB,
        new Page.GetByRoleOptions().setName("All People").setExact(true));
    this.incomeInvitations = page.getByRole(AriaRole.TAB,
        new Page.GetByRoleOptions().setName("Income invitations").setExact(true));
    this.outcomeInvitations = page.getByRole(AriaRole.TAB,
        new Page.GetByRoleOptions().setName("Outcome invitations").setExact(true));
    this.emptyState = page.getByRole(AriaRole.TABPANEL)
        .getByText("There are no users yet", new Locator.GetByTextOptions().setExact(true));
    this.search = page.getByRole(AriaRole.TEXTBOX,
        new Page.GetByRoleOptions().setName("search people").setExact(true));
    this.rows = page.getByRole(AriaRole.TABPANEL).getByRole(AriaRole.ROW)
        .filter(new Locator.FilterOptions().setHas(page.getByRole(AriaRole.ROWHEADER)));
  }

  static void loadTab(Page page, String operation, Runnable click) {
    Response response = page.waitForResponse(
        result -> result.url().endsWith("/graphql")
            && result.request().postData() != null
            && result.request().postData().contains("\"operationName\":\"" + operation + "\""),
        click);
    if (!response.ok() || JsonParser.parseString(response.text()).getAsJsonObject().has("errors")) {
      throw new IllegalStateException("Failed to load " + operation + " (HTTP " + response.status() + ")");
    }
  }

  private void clickTab(Locator tab, String operation) {
    if ("true".equals(tab.getAttribute("aria-selected"))) {
      tab.click();
    } else {
      loadTab(page, operation, tab::click);
    }
  }

  @Step("Открыть вкладку Friends")
  public PeoplePage clickFriends() {
    clickTab(friends, "GetFriends");
    return this;
  }

  @Step("Открыть вкладку All People")
  public PeoplePage clickAllPeople() {
    allPeople.click();
    return this;
  }

  @Step("Открыть вкладку Income invitations")
  public PeoplePage clickIncomeInvitations() {
    clickTab(incomeInvitations, "GetInvitations");
    return this;
  }

  @Step("Открыть вкладку Outcome invitations")
  public PeoplePage clickOutcomeInvitations() {
    clickTab(outcomeInvitations, "GetOutcomeInvitations");
    return this;
  }

  @Step("Найти пользователя {username}")
  public PeoplePage searchPeople(String username) {
    search.fill(username);
    search.press("Enter");
    return this;
  }

  @Step("Нажать Add у пользователя {username} и дождаться ответа API")
  public PeoplePage clickAdd(String username) {
    page.waitForResponse(
        response -> response.url().endsWith("/graphql")
            && String.valueOf(response.request().postData()).contains("FriendshipAction"),
        () -> row(username).getByRole(AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName("Add").setExact(true)).click());
    return this;
  }

  @Step("Проверить, что в таблице ровно пользователи {usernames}")
  public PeoplePage checkThatPeople(List<String> usernames) {
    assertThat(rows).hasCount(usernames.size());
    usernames.forEach(username -> assertThat(row(username)).isVisible());
    return this;
  }

  @Step("Проверить кнопки {actions} в строке пользователя {username}")
  public PeoplePage checkThatActionsOf(String username, String... actions) {
    Locator person = row(username);
    assertThat(person.getByRole(AriaRole.BUTTON)).hasCount(actions.length);
    for (String action : actions) {
      assertThat(person.getByRole(AriaRole.BUTTON,
          new Locator.GetByRoleOptions().setName(action).setExact(true))).isVisible();
    }
    return this;
  }

  @Step("Проверить сообщение о пустом списке и отсутствие пользователей")
  public PeoplePage checkThatNoUsers() {
    assertThat(emptyState).isVisible();
    assertThat(rows).hasCount(0);
    return this;
  }

  @Step("Проверить, что приглашение пользователю {username} ждёт ответа")
  public PeoplePage checkThatInvitationSent(String username) {
    assertThat(row(username).getByText("Waiting...", new Locator.GetByTextOptions().setExact(true))).isVisible();
    return this;
  }

  @Step("Найти строку пользователя {username}")
  private Locator row(String username) {
    return rows.filter(new Locator.FilterOptions().setHas(page.getByRole(AriaRole.CELL,
        new Page.GetByRoleOptions().setName(username).setExact(true))));
  }
}
