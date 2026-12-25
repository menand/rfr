package io.student.rangiffler.ui.page;

import com.google.gson.JsonParser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.ui.component.PeopleTable;

public final class PeoplePage {
  public static final String URL = TestConfig.frontUrl() + "/people";
  private final Page page;
  private final Locator search;
  private final PeopleTable table;

  public PeoplePage(Page page) {
    this.page = page;
    this.table = new PeopleTable(page);
    this.search = page.getByRole(AriaRole.TEXTBOX,
        new Page.GetByRoleOptions().setName("search people").setExact(true));
  }

  static void loadTab(Page page, PeopleTab tab, Runnable click) {
    Response response = page.waitForResponse(
        result -> result.url().endsWith("/graphql")
            && result.request().postData() != null
            && result.request().postData().contains("\"operationName\":\"" + tab.operation() + "\""),
        click);
    if (!response.ok() || JsonParser.parseString(response.text()).getAsJsonObject().has("errors")) {
      throw new IllegalStateException("Failed to load " + tab.operation() + " (HTTP " + response.status() + ")");
    }
  }

  @Step("Открыть вкладку {tab.title}")
  public PeoplePage openTab(PeopleTab tab) {
    Locator button = page.getByRole(AriaRole.TAB,
        new Page.GetByRoleOptions().setName(tab.title() + " BROKEN").setExact(true));
    if ("true".equals(button.getAttribute("aria-selected"))) {
      button.click();
    } else {
      loadTab(page, tab, button::click);
    }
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
