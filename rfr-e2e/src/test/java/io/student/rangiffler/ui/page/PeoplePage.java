package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.PeopleTable;
import io.student.rangiffler.ui.component.Snackbar;
import java.util.Arrays;
import java.util.stream.Collectors;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeoplePage {
  public static final String URL = TestConfig.frontUrl() + "/people";
  private final Page page;
  private final Locator search;
  private final PeopleTable table;
  private final Snackbar snackbar;

  public PeoplePage(Page page) {
    this.page = page;
    this.search = page.getByRole(AriaRole.TEXTBOX,
        new Page.GetByRoleOptions().setName("search people").setExact(true));
    this.table = new PeopleTable(page);
    this.snackbar = new Snackbar(page);
  }

  @Step("Открыть страницу People")
  public PeoplePage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Открыть вкладку {tab}")
  public PeoplePage openTab(PeopleTab tab) {
    page.getByRole(AriaRole.TAB,
        new Page.GetByRoleOptions().setName(tab.title()).setExact(true)).click();
    return this;
  }

  @Step("Проверить ARIA-снимок вкладок People и панели {selected}")
  public PeoplePage checkThatTabsAriaSnapshot(PeopleTab selected) {
    String tabs = Arrays.stream(PeopleTab.values())
        .map(tab -> "  - tab \"" + tab.title() + "\"" + (tab == selected ? " [selected]" : ""))
        .collect(Collectors.joining("\n"));
    assertAll("Вкладки People не соответствуют открытой панели " + selected,
        () -> assertThat(page.getByRole(AriaRole.TABLIST)).matchesAriaSnapshot("""
            - tablist "People tabs":
              - /children: deep-equal
            %s
            """.formatted(tabs)),
        () -> assertThat(page.getByRole(AriaRole.TABPANEL)).matchesAriaSnapshot("""
            - tabpanel "%s":
              - /children: deep-equal
              - textbox "search people":
                - /placeholder: Search people
              - button "search"
              - paragraph: There are no users yet
            """.formatted(selected.title())));
    return this;
  }

  @Step("Проверить уведомление на странице People: {notification}")
  public PeoplePage checkThatNotification(Notification notification) {
    snackbar.checkThatShown(notification);
    return this;
  }

  @Step("Проверить уведомление на странице People с текстом сервера: {message}")
  public PeoplePage checkThatNotification(String message) {
    snackbar.checkThatShown(message);
    return this;
  }

  @Step("Найти пользователя {username}")
  public PeoplePage searchPeople(String username) {
    search.fill(username);
    search.press("Enter");
    return this;
  }

  @Step("Получить таблицу пользователей")
  public PeopleTable table() {
    return table;
  }
}
