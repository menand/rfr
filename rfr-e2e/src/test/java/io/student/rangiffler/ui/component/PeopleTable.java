package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.function.Executable;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeopleTable {
  private final Page page;
  private static Locator panel;
  private final Locator rows;
  private final Locator loader;

  public PeopleTable(Page page) {
    this.page = page;
    synchronized (PeopleTable.class) {
      if (panel == null) {
        panel = page.getByRole(AriaRole.TABPANEL);
      }
    }
    this.rows = panel.getByTestId("people-row");
    this.loader = panel.getByRole(AriaRole.PROGRESSBAR,
        new Locator.GetByRoleOptions().setName("Loading users").setExact(true));
  }

  public Page panelOwner() {
    return panel.page();
  }

  @Step("Найти строку пользователя {username}")
  public PeopleRow row(String username) {
    return new PeopleRow(rowOf(username), username);
  }

  @Step("Проверить, что в таблице ровно пользователи {usernames}")
  public PeopleTable checkThatPeople(List<String> usernames) {
    assertAll("Состав таблицы People не соответствует списку " + usernames,
        Stream.concat(
            Stream.<Executable>of(() -> assertThat(rows).hasCount(usernames.size())),
            usernames.stream().<Executable>map(username -> () -> assertThat(rowOf(username)).isVisible())
        ));
    return this;
  }

  @Step("Проверить, что на вкладке нет пользователей")
  public PeopleTable checkThatEmpty() {
    assertAll("Вкладка People не показывает пустой список пользователей",
        () -> assertThat(panel.getByText("There are no users yet",
            new Locator.GetByTextOptions().setExact(true))).isVisible(),
        () -> assertThat(panel.getByRole(AriaRole.ALERT)).hasCount(0),
        () -> assertThat(rows).hasCount(0));
    return this;
  }

  @Step("Проверить, что таблица показывает загрузку пользователей")
  public PeopleTable checkThatLoaderShown() {
    assertThat(loader).isVisible();
    return this;
  }

  @Step("Проверить, что загрузка пользователей в таблице закончилась")
  public PeopleTable checkThatLoaderHidden() {
    assertThat(loader).hasCount(0);
    return this;
  }

  @Step("Проверить скриншот таблицы People по эталону {name}")
  public PeopleTable checkThatScreenshot(String name) {
    Locator table = panel.getByRole(AriaRole.TABLE, new Locator.GetByRoleOptions().setName("People").setExact(true));
    assertAll("Таблица People не готова к снимку " + name,
        () -> assertThat(table).isVisible(),
        this::checkThatLoaderHidden);
    rows.locator("img").all().forEach(image -> assertThat(image).hasJSProperty("complete", true));
    new ScreenshotAssertions(BaselineStore.current()).assertMatches(name, table.screenshot(
        new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
    return this;
  }

  private Locator rowOf(String username) {
    return rows.filter(new Locator.FilterOptions().setHas(
        page.getByText(username, new Page.GetByTextOptions().setExact(true))));
  }
}
