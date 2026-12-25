# Домашнее задание к занятию 05. PW Java: модель браузера и локаторы

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Публичный API классов задан заранее, придумывать его не нужно. Объем — около 5 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Код занятия

Начать ДЗ можно одним из двух способов.

**Из бандла.** Бандлы предыдущих занятий уже применены. Подтяните код занятия из бандла `rfr-l05.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

```bash
git fetch ./rfr-l05.bundle v3/l05-pw-intro-live:v3/l05-pw-intro-live
git switch -c hw/05-travels v3/l05-pw-intro-live
```

**Вручную, без бандла.** Повторите за преподавателем все, что было написано на занятии, в своей ветке от результата предыдущего ДЗ. Перед началом задач ваш проект должен совпадать с состоянием на конец занятия: `@UiTest` с `BrowserOptions` и таймаутами, `PeoplePage.openTab(PeopleTab)`, компоненты `PeopleTable` и `PeopleRow`, строка таблицы людей с `data-test-id="people-row"` и зеленый `./gradlew e2e`. Если что-то не сходится, сверьтесь с бандлом или записью занятия, иначе задачи могут не лечь на ваш код.

## Базовая часть

### Б1. Trace упавшего теста в Allure (1 ч)

**Образец с занятия:** `BrowserTimeoutExtension` — `BeforeEachCallback`, который берет контекст теста через `BrowserContextExtension.getOrCreateBrowserContext(context)` и подключен через `@UiTest`; Gradle-задача `installPlaywright` — вызов CLI Playwright через `JavaExec`.

**Что сделать.** Расширение, которое записывает trace каждого UI-теста и прикладывает его к отчету только у упавших, и задача Gradle, которая открывает trace в TraceViewer.

```java
public final class BrowserTraceExtension implements BeforeEachCallback, AfterTestExecutionCallback {
  @Override public void beforeEach(ExtensionContext context);
  @Override public void afterTestExecution(ExtensionContext context) throws IOException;
}
```

- `beforeEach`: `context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true))`.
- `afterTestExecution`: если `context.getExecutionException()` пуст, просто `tracing().stop()`. Иначе trace сохраняется во временный файл (`tracing().stop(new Tracing.StopOptions().setPath(file))`), прикладывается через `Allure.attachment("Playwright trace", "application/zip", stream, AttachmentOptions.withFileExtension("zip"))`, и файл удаляется.
- Подключение — в `@ExtendWith` аннотации `@UiTest`, рядом с `BrowserTimeoutExtension`.

Задача по образцу `installPlaywright`:

```groovy
tasks.register('showTrace', JavaExec) {
    description = 'Opens a Playwright trace in TraceViewer: -Ptrace=<path to trace.zip>'
    classpath = sourceSets.test.runtimeClasspath
    mainClass = 'com.microsoft.playwright.CLI'
    argumentProviders.add({ ['show-trace', gradle.startParameter.currentDir.toPath()
        .resolve(providers.gradleProperty('trace').get()).toString()] } as CommandLineArgumentProvider)
}
```

**Готово, когда:** у зеленых тестов в `build/allure-results` нет ни одного `trace.zip`. Красная проверка: сломайте локатор вкладки в `PeoplePage`, найдите в Allure `trace.zip`, откройте его через `./gradlew :rfr-e2e:showTrace -Ptrace=<путь>` и приложите к PR скриншот шага, на котором тест ждал элемент. Правку откатите через `git revert`.

### Б2. People на узком экране (40 мин)

**Образец с занятия:** `data-test-id="people-row"` на строке таблицы во фронте и поиск строки по нему в `PeopleTable`.

**Что сделать.** Запустите `./gradlew e2e --tests '*TabTest' -Drfr.viewportWidth=390 -Drfr.viewportHeight=844`. Прогон красный: уже 900 px таблица людей превращается в карточки, а `data-test-id` стоит только на строке таблицы. Откройте trace упавшего теста из Б1 и убедитесь в этом сами, затем почините:

1. Во фронте — атрибут `data-test-id="people-row"` на карточке узкой раскладки в `rfr-gql-client/src/components/PeopleTable/index.tsx`, без изменения разметки и стилей.
2. В `PeopleTable` строку пользователя ищите по точному тексту, а не по ячейке: в карточке нет элементов с ролью `cell`.

   ```java
   private Locator rowOf(String username) {
     return rows.filter(new Locator.FilterOptions().setHas(
         page.getByText(username, new Page.GetByTextOptions().setExact(true))));
   }
   ```

**Готово, когда:** тесты People зеленые на 1920×1080 и на 390×844.

### Б3. `MyTravelsPage` и компонент `PhotoCard` (1,5 ч)

**Образец с занятия:** тройка `PeoplePage → PeopleTable → PeopleRow`: страница отдает компонент повторяющегося элемента, компонент ищется по test-id и уникальному тексту, кнопки — только внутри компонента.

**Что сделать.** То же для ленты My travels: страница `ui/page/MyTravelsPage`, повторяющийся элемент — карточка фото `ui/component/PhotoCard`.

Сначала фронт. У карточки нет ни роли, ни доступного имени, поэтому семь карточек не отличить. Правка `rfr-gql-client/src/components/PhotoCard/index.tsx` — только атрибуты:

```tsx
import {FC, MouseEvent, useContext, useId, useState} from 'react';
// внутри компонента
const countryId = useId();
const descriptionId = useId();
// на Card
<Card className="photo-card" role="article" aria-labelledby={`${countryId} ${descriptionId}`} ...>
// на элементе с названием страны
id={countryId}
// на Typography с описанием
id={descriptionId}
```

`useId()` дает уникальные id на каждую карточку; с постоянными id на странице из семи карточек они бы совпали.

Затем Page Object и компонент:

```java
// MainPage
public MyTravelsPage clickMyMap();

public final class MyTravelsPage {
  public MyTravelsPage(Page page);
  public MyTravelsPage clickOnlyMyTravels();
  public MyTravelsPage clickWithFriends();
  public MyTravelsPage filterByCountry(String country);
  public MyTravelsPage clickResetCountryFilter(String country);
  public PhotoCard card(String description);
  public MyTravelsPage checkThatCardCount(int count);
  public MyTravelsPage checkThatVisitedCountries(String text);
  public MyTravelsPage checkThatCountryFilter(String country);
  public MyTravelsPage checkThatNoCountryFilter(String country);
}

public final class PhotoCard {
  public PhotoCard(Locator card, String description);
  public PhotoCard checkThatOwnerMenuVisible();
  public PhotoCard checkThatOwnerMenuAbsent();
  public PhotoCard checkThatLikes(String likes);   // текст "2 likes"
}
```

Локаторы:

| Элемент | Локатор |
|---|---|
| Карточка | `getByRole(ARTICLE).filter(hasText(description))` |
| Кнопки карточки | `getByRole(BUTTON)` с точным именем `Photo actions` и `like` **внутри карточки** |
| Переключатель | кнопки `Only my travels` и `With friends` |
| Счетчик стран | кнопка с именем «N countries visited»; проверяйте текст, пока список закрыт: пока он открыт, имя счетчика заменяется содержимым списка |
| Список стран | открывается кликом по счетчику, роль `tooltip`; страну выбирайте **внутри** `getByRole(TOOLTIP)`: та же страна есть кнопкой на карте |
| Чип фильтра | кнопка `Country filter: <страна>`, кнопка сброса `Reset country filter` вложена в чип |

Число карточек проверяйте только через `assertThat(cards).hasCount(n)`: сразу после входа лента еще грузится, и `count()` бывает 0.

**Готово, когда:** ни одного `nth`, `first()`, `last()` и CSS-класса MUI. Красная проверка: найдите `like` от страницы, а не от карточки, приложите к PR сообщение strict mode violation и откатите правку через `git revert`.

### Б4. `MyTravelsMockTest` (1 ч)

**Образец с занятия:** тесты `*TabTest` и вход через `PeopleLogin.open`.

Лента пока mock (`rfr-api/src/main/resources/mock/query_feed*.json`): у любого пользователя одни и те же семь фото. Поэтому тест проверяет UI, а не сохранение, и это видно из имени класса и `@DisplayName` («на mock-ленте»).

**Что сделать.**

```java
// data/MockPhoto — фото из моков, значения берите из JSON, а не из интерфейса
public enum MockPhoto {
  AMSTERDAM("Netherlands", "Амстердам!", true),
  // ... остальные шесть
  ;
  public String country();
  public String description();
  public boolean own();     // фото пользователя или друга
}

// test/travels/TravelsLogin — по образцу PeopleLogin
final class TravelsLogin {
  static MyTravelsPage open(Page page, TestUser user);
}
```

Названия стран — как в справочнике (`Czech Republic`, не `Czechia`). Тесты в `test/travels/MyTravelsMockTest`:

| Тест | Проверка |
|---|---|
| `onlyMyTravelsShowsOwnPhotos` | после входа 4 карточки и счетчик своих стран |
| `withFriendsAddsFriendsPhotos` | With friends — 7 карточек и счетчик всех стран |
| `onlyMyTravelsHidesFriendsPhotosAgain` | With friends, затем Only my travels — снова 4 |
| `countryFilterNarrowsFeedUntilReset` | фильтр Netherlands — чип и одна карточка; сброс — исходное число |
| `ownerMenuOnlyOnOwnPhotos` | у своего фото есть `Photo actions`, у фото друга нет |
| `cardShowsMockLikes` | у карточки с лайками в моке — текст «N likes» |

Без `reload()` и без действий, меняющих данные.

**Готово, когда:** `./gradlew e2e --tests '*MyTravelsMockTest'` зеленый два раза подряд.

### Б5. Правила skill про карточки и списки (30 мин, с агентом)

Дайте агенту промпт:

> Прочитай `.claude/skills/rfr-page-objects/SKILL.md`, `PeopleTable`, `PeopleRow`, `MyTravelsPage` и `PhotoCard`. Добавь в конец skill раздел «Из практики ДЗ 5: карточки и списки» с правилами 16–20 в стиле существующих:
> 16. Повторяющийся элемент (строка, карточка) — компонент в `ui/component`; ищется от роли или test-id и уникального текста, а не по позиции.
> 17. Кнопки повторяющегося элемента ищутся только внутри компонента: от страницы они дают strict mode violation.
> 18. Размер списка — `assertThat(list).hasCount(n)`, а не `count()`.
> 19. Если раскладка меняется по ширине, локатор работает в обеих: test-id на обоих вариантах разметки и поиск по тексту, а не по роли `row` или `cell`; проверка — прогон на 390×844.
> 20. Если доступное имя элемента меняется в другом состоянии, элемент ищется в том состоянии, в котором с ним действуют; выбор из всплывающего списка — внутри его роли.
>
> Не меняй другие правила. Затем сделай ревью `PhotoCard` и `MyTravelsPage` по всему skill и перечисли нарушения.

Нарушения из ревью проверьте и исправьте.

**Готово, когда:** правила в skill, в PR — ответ агента.

## Задачи со звездочкой

1. **⭐ Замеры в TraceViewer.** Через Pick locator в TraceViewer измерьте, сколько элементов находят локаторы чипа фильтра, кнопки сброса и счетчика стран на 1920 и на 390 px. В PR — таблица «локатор / 1920 / 390» и одна фраза, почему этим элементам test-id не нужен.
2. **⭐ My Travels на узком экране.** Прогоните `MyTravelsMockTest` на 390×844 и почините то, что упадет.
3. **⭐ Локаторы от агента с доказательством.** Попросите агента исследовать ленту через Playwright MCP на 1920 и 390 px и предложить локаторы `PhotoCard` с доказательством из accessibility snapshot, что каждый однозначен при семи карточках. Сравните с таблицей из Б3 и запишите, где агент ошибся.

## Как сдать

PR в ваш форк. В описании: скриншот из TraceViewer (Б1), сообщение strict mode violation (Б3), ответ агента (Б5), что сделал агент и что вы руками.

Проверяем: `./gradlew e2e` и `./gradlew e2e --tests '*TabTest' -Drfr.viewportWidth=390 -Drfr.viewportHeight=844` на поднятом стенде — оба зеленые, а в `build/allure-results` нет ни одного `trace.zip`; `git grep -nE "nth\(|first\(\)|last\(\)|\.Mui" rfr-e2e/src` пуст; в diff `rfr-gql-client` только атрибуты, `npm run lint` и `tsc` чистые.
