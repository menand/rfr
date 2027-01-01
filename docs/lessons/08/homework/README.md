# Домашнее задание к занятию 08. PW 4: скриншотные и ARIA snapshot тесты

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Публичный API классов задан заранее, придумывать его не нужно. Объем — около 5,5 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Код занятия

Начать ДЗ можно одним из двух способов.

**Из бандла.** Бандлы предыдущих занятий уже применены. Подтяните код занятия из бандла `rfr-l08.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

```bash
git fetch ./rfr-l08.bundle v3/l08-pw-visual-live:v3/l08-pw-visual-live
git switch -c hw/08-visual v3/l08-pw-visual-live
```

**Вручную, без бандла.** Повторите за преподавателем все, что было написано на занятии, в своей ветке от результата ДЗ 07. Перед началом задач ваш проект должен совпадать с состоянием на конец занятия:

- фронт: у кнопки `Photo actions` есть `aria-haspopup`, `aria-controls` и `aria-expanded`, у кнопки лайка `aria-pressed`; у таблицы People `aria-label="People"` вместо `aria-labelledby` на несуществующий `tableTitle`, username в строке — `rowheader`, компактная раскладка People — `list` из `listitem`; у сетки ленты `data-test-id="photo-feed"`;
- версии модулей подняты: `rfr-gql-client` 0.1.0, `rfr-api` и `rfr-auth` 1.1.0; правило «одна минорная версия на PR» записано в `CLAUDE.md` и `README.md` каждого модуля и проверяется хуком `.claude/hooks/version-bump.sh` (событие `Stop`);
- `PhotoCard.checkThatAriaSnapshot` и две перегрузки `PeopleRow.checkThatAriaSnapshot` сравнивают элемент со строгим шаблоном (`/children: deep-equal`), динамические части передает тест; `FriendStatus.labels()` отдает тексты ячейки действий;
- ARIA-тесты: `MyTravelsMockTest.cardMatchesAriaSnapshot` по всем `MockPhoto`, по одному тесту в `FriendsTabTest`, `IncomeInvitationsTabTest` и `OutcomeInvitationsTabTest`;
- `BrowserOptions` задает `deviceScaleFactor=1`, `ColorScheme.LIGHT`, `ReducedMotion.REDUCE`, `locale=en-US`, `timezoneId=UTC`;
- пакет `visual`: `BaselineStore` (эталоны по ОС и браузеру), `ScreenshotAssertions` на библиотеке `com.github.romankh3:image-comparison:4.4.0`, `ScreenshotDiff`, `ScreenshotMismatchError`, `MissingBaselineException`, `BaselineWrittenException`; ключи `rfr.screenshotDir` и `rfr.updateScreenshots`;
- `ScreenshotDiffExtension` подключен в `@UiTest` и прикладывает к Allure image diff каждого расхождения, в том числе внутри `assertAll`; пробы `jupiter/probe/ScreenshotDiffExtensionTest`;
- `PhotoCard.checkThatScreenshot` и `MyTravelsPage.checkThatCardsScreenshot`, тест `test/travels/MyTravelsVisualTest`, эталоны `rfr-e2e/src/test/resources/screenshots/macos/chromium/`; правило 24 skill `rfr-page-objects` про скриншотные проверки;
- `./gradlew :rfr-e2e:test` (пробы) и `./gradlew e2e` зеленые. На Windows и Linux `MyTravelsVisualTest` пропускается с подсказкой снять эталон: эталоны своей платформы вы снимете в Б2.

Если что-то не сходится, сверьтесь с бандлом или записью занятия, иначе задачи могут не лечь на ваш код.

## Базовая часть

### Б1. `@Theme` — тема как условие теста (2 ч)

**Образец с занятия:** `BrowserOptions` делает кадр детерминированным (DPR, тема, анимации, локаль, часовой пояс) для всех тестов; `ScreenshotDiffExtension` — extension, подключенный через `@UiTest`, и пробы к нему через EngineTestKit.

Сейчас каждый тест идет в светлой теме, тёмную не проверяет ни один. Сделайте тему условием теста, которое задается аннотацией.

**Как приложение выбирает тему.** `ColorScheme.DARK` в `BrowserOptions` не помогает: MUI хранит выбор пользователя в `localStorage` под ключом `mui-mode` и берет тему оттуда (`rfr-gql-client/src/main.tsx`, `useColorScheme`). Поэтому extension должен:

1. записать `mui-mode` в localStorage до первой отрисовки приложения — скриптом инициализации контекста `BrowserContext.addInitScript(...)`, который выполняется перед кодом любой страницы;
2. согласовать с ним эмулируемую тему браузера: `page.emulateMedia(new Page.EmulateMediaOptions().setColorScheme(...))` для уже открытых страниц (`browser.pages()`) и для новых (`browser.onPage(...)`).

Клик по переключателю темы в шапке не подходит: это лишнее действие в предусловии, первые кадры светлые, а на гостевой странице переключателя нет.

**Что сделать.**

```java
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ThemeExtension.class)
public @interface Theme {
  Mode value();

  enum Mode {
    LIGHT("light", ColorScheme.LIGHT),
    DARK("dark", ColorScheme.DARK);

    public ColorScheme scheme();
    public String script();     // "window.localStorage.setItem('mui-mode', '<light|dark>');"
    public String toString();   // "light" / "dark" для текста шагов
  }
}

public final class ThemeExtension implements BeforeEachCallback {
  @Override public void beforeEach(ExtensionContext context);
  static Optional<Theme.Mode> mode(ExtensionContext context);
}
```

- `mode`: аннотация метода сильнее аннотации класса; аннотация внешнего класса действует во вложенном. Готовый способ — `AnnotationSupport.findAnnotation(context.getTestMethod(), Theme.class)`, затем `.or(() -> AnnotationSupport.findAnnotation(context.getRequiredTestClass(), Theme.class, context.getEnclosingTestClasses()))`.
- `beforeEach`: если тема задана, в шаге Allure «Включить тему … до первой загрузки страницы» берет контекст через `BrowserContextExtension.getOrCreateBrowserContext(context)` и делает два действия выше. Без аннотации тест идет в светлой теме, как сейчас.
- `SessionExtension` применяет ту же тему к контексту сессии сразу после его создания: тема — условие всего теста, а не одного окна.

Пробы в `jupiter/probe/ThemeExtensionTest` через EngineTestKit, мишени — отдельные классы верхнего уровня с `@ProbeTarget`. Мишень открывает гостевую страницу и публикует через `TestReporter` класс темы у `<html>` и цвет фона `body`. Проба проверяет то, что видит страница, а не то, что extension что-то вызвал.

| Проба | Мишень | Ожидание |
|---|---|---|
| `darkThemeOnMethodRendersDarkPage` | `@Theme(DARK)` на методе | страница тёмная |
| `methodThemeOverridesClassTheme` | `DARK` на классе, `LIGHT` на методе | страница светлая |
| `pageWithoutThemeIsLight` | без аннотации | страница светлая |
| `outerClassThemeReachesNestedClass` | `DARK` на внешнем классе, тест во `@Nested` | страница тёмная |
| `themeReachesSessionContext` | `@Theme(DARK)` и `@Session GuestSession` | страница сессии тёмная |

**Готово, когда:** пробы зеленые, `./gradlew e2e` зеленый, эталоны занятия не изменились. Обновите строку пакета `jupiter` в `rfr-e2e/README.md`.

### Б2. Скриншоты в двух темах (1,5 ч)

**Образец с занятия:** `PhotoCard.checkThatScreenshot` и `MyTravelsPage.checkThatCardsScreenshot`: дождаться загрузки картинок и данных, снять кадр с отключенными анимациями и скрытым курсором, сравнить через `ScreenshotAssertions`; тест `MyTravelsVisualTest`.

**Что сделать.**

1. `MyTravelsVisualTest` — в двух темах без дублирования кода теста: вложенные классы `Light` и `Dark` с `@Nested` и `@Theme` на классе, имя эталона заканчивается темой (`travels-card-paris-light`, `travels-card-paris-dark`). Эталоны занятия переименуйте в `-light` без изменения содержимого (`git mv`).
2. Скриншот People по тому же образцу:

   ```java
   // PeopleTable — ждет, пока исчезнет индикатор загрузки и загрузятся картинки строк,
   // снимает таблицу с Screenshot animations DISABLED и caret HIDE, сравнивает через ScreenshotAssertions
   @Step("Проверить скриншот таблицы People по эталону {name}")
   public PeopleTable checkThatScreenshot(String name);

   // test/people/PeopleVisualTest — вложенные Light и Dark
   @Test
   void friendsMatchBaseline(Page page, GqlStubs stubs, @User TestUser user);
   ```

   Настоящий друг у каждого прогона свой, и кадр бы не совпадал. Поэтому тест подменяет `GetFriends` файлом из ДЗ 07: `stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json")`. Эталоны — `people-friends-light` и `people-friends-dark`.
3. Эталоны своей платформы снимите прогоном с `-Drfr.updateScreenshots=true`: тесты без эталона пропускаются с сообщением о записи. Откройте каждый PNG и убедитесь, что тёмный действительно тёмный, а светлый совпадает с тем, что видит пользователь. Эталоны закоммитьте отдельным коммитом.

**Готово, когда:** все скриншотные тесты зеленые. Красная проверка: поменяйте тему у одного теста, чтобы он сравнивал тёмный кадр со светлым эталоном. Тест падает, а в Allure у него image diff, хотя тест для этого ничего не делает. Приложите сообщение и скриншот вложения к PR, откатите правку через `git revert`.

### Б3. Три исправления доступности с агентом (2 ч)

**Образец с занятия:** агент через Playwright MCP снял ARIA snapshot карточки фото и строк People, нашел, что не так с разметкой, исправил только атрибуты и закрепил исправление `checkThatAriaSnapshot` со строгим шаблоном.

**Что сделать.** То же на трех местах фронта, которые на занятии не проверялись. Работа с фронтом — у агента, ваша часть — постановка, проверка и тесты.

| Место | Баг | Исправление |
|---|---|---|
| Вкладки People (`PeoplePage/index.tsx`) | панели вкладок ссылаются на `simple-tab-*`, а у вкладок нет таких id: у панелей нет доступного имени | `id="simple-tab-friends"`, `simple-tab-all`, `simple-tab-outcome`, `simple-tab-income` у `Tab` |
| Ошибка загрузки картинки в диалоге Add photo (`ImageUpload`) | ошибка не объявляется скринридеру и не связана с кнопкой | у блока ошибки `role="alert"` и `id` из `useId()`, у кнопки `aria-describedby` на него, пока ошибка есть |
| Список стран по счетчику «N countries visited» | всплывающий список — безымянный `tooltip` | у popper `role: "dialog"` и `aria-label: "Photos per country"`, у кнопки `aria-haspopup="dialog"` |

Промпт агенту:

> Исправь доступность трех мест `rfr-gql-client` по таблице: <таблица выше>. Сначала через Playwright MCP под пользователем стенда сними ARIA snapshot каждого места и покажи, что баг есть. Правила: логику компонентов не трогай, добавляй только атрибуты в DOM; сначала ищи свойство MUI (`slotProps`, `aria-*` у компонента, семантический `component`), а не обходной путь. Одно исправление — один коммит, сообщение называет баг. После исправлений сними snapshot снова и покажи разницу. Подними минорную версию `rfr-gql-client` один раз за PR.

Проверьте каждое исправление сами снимком в MCP или клавиатурой. Затем закрепите их тестами по образцу `checkThatAriaSnapshot`:

```java
// PeoplePage
public PeoplePage checkThatTabsAriaSnapshot(PeopleTab selected);
// IncomeInvitationsTabTest
@Test void tabsNameOpenPanel(Page page, @User TestUser user);

// ui/component/PhotoDialog — диалог Add photo
public PhotoDialog(Page page);
public PhotoDialog clickSave();
public PhotoDialog checkThatMissingImageAriaSnapshot(String country);
// MyTravelsPage
public PhotoDialog clickAddPhoto();
// test/travels/AddPhotoDialogTest
@Test void saveWithoutImageAnnouncesUploadError(Page page, @User TestUser user);

// MyTravelsPage — локатор списка стран теперь getByRole(DIALOG, "Photos per country"), filterByCountry ищет страну в нем
public MyTravelsPage clickVisitedCountries();
public MyTravelsPage checkThatCountriesAriaSnapshot(String label);
// MyTravelsMockTest
@Test void visitedCountriesOpenAsNamedDialog(Page page, @User TestUser user);
```

Шаблоны строгие (`/children: deep-equal`), динамические части передает тест (правила занятия и skill `rfr-page-objects`).

**Готово, когда:** новые ARIA-тесты и `./gradlew e2e` зеленые. Красная проверка: откатите через `git revert` коммит одного исправления — его тест падает на старой разметке. Приложите сообщение к PR и верните исправление revert'ом этого revert'а.

## Задачи со звездочкой

1. **⭐ Почему DARK остается светлым.** До Б1 временно поставьте в `BrowserOptions` `ColorScheme.DARK` и снимите скриншот ленты. Найдите в коде фронта и документации MUI, почему приложение осталось светлым, и объясните в PR своими словами.
2. **⭐ Еще две пробы темы.** Тема действует на новую страницу основного контекста, открытую тестом; тест только с `@Session` (без `Page`) не получает лишнюю страницу основного контекста из-за `@Theme`. Мишени и пробы — по образцу Б1.
3. **⭐ Ревью темы агентом.** Попросите `test-reviewer` проверить Б1: кто владеет настройкой темы, может ли тема одного теста попасть в другой при параллельном запуске, действует ли тема на контексты `@Session`. Каждое замечание проверьте, исправьте подтвержденные и запишите неверные.
4. **⭐ Аудит всего фронта.** Агент обходит все экраны `rfr-gql-client` через Playwright MCP и читает код компонентов: шапка и боковое меню, My travels (лента, фильтр, карта, диалоги фото), People (вкладки, таблица, компактная раскладка), профиль, уведомления. Результат — таблица находок: экран, компонент и строка кода, что не так, доказательство, кого задевает, уровень (критичная — мешает пользователю скринридера или клавиатуры выполнить задачу экрана). Вы проверяете каждую находку, вычеркиваете ложные с причиной; агент исправляет только подтвержденные критичные, некритичные оформляются черновиками issue. Отдельно запишите, где агент ошибся.
5. **⭐ Скриншот профиля.** По образцу Б2 — скриншотный тест страницы профиля в двух темах.

## Как сдать

PR в ваш форк. В описании: сообщение падения и скриншот image diff из Б2, промпт и ответ агента из Б3, список коммитов исправлений, сообщение падения из красной проверки Б3, что сделал агент и что вы руками.

Проверяем: `./gradlew :rfr-e2e:test` — пробы зеленые; `./gradlew e2e` зеленый; в PR версия `rfr-gql-client` поднята один раз.
