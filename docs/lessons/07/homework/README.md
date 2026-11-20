# Домашнее задание к занятию 07. PW Java: доменные проверки и сеть

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Публичный API классов задан заранее, придумывать его не нужно. Объем — около 5 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Код занятия

Начать ДЗ можно одним из двух способов.

**Из бандла.** Бандлы предыдущих занятий уже применены. Подтяните код занятия из бандла `rfr-l07.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

```bash
git fetch ./rfr-l07.bundle v3/l07-pw-checks-network-live:v3/l07-pw-checks-network-live
git switch -c hw/07-stubs v3/l07-pw-checks-network-live
```

**Вручную, без бандла.** Повторите за преподавателем все, что было написано на занятии, в своей ветке от результата ДЗ 06. Перед началом задач ваш проект должен совпадать с состоянием на конец занятия:

- в пакете `domain` лежат `FriendStatus`, `PeopleAction` и `Notification`, у каждого есть `toString` для текста шагов;
- `PeopleRow.checkThatStatus(FriendStatus)` заменил `checkThatActions` и `checkThatWaiting`, тесты вкладок People проверяют статус строки;
- несколько проверок в одном методе Page Object собраны в `assertAll` с сообщением о бизнес-сущности (правило 23 skill `rfr-page-objects`), объекты в тексте `@Step` выводят себя через `toString` (правило 15 skill `rfr-test-review`);
- в пакете `network` лежат `GqlRequest`, `AwaitedGqlOperation`, `GqlOperation`, `GqlStubs`, `HeldOperation`, `StubbedOperation` и `GqlErrorType`, в зависимостях `rfr-e2e` есть Jackson 3 (`tools.jackson.core:jackson-databind`);
- `GqlStubsExtension` подключен в `@UiTest` и отдает тесту один параметр `GqlStubs` основного контекста;
- `@Session(useStubs = true)` кладет стабы второго контекста в record сессии: `GuestSession.stubs()` и `UserSession.stubs()`;
- `PeopleLoaderTest` удерживает `GetPeople` и проверяет индикатор загрузки, `PhotoDeletionTest` подменяет `GetFeed` файлом `gql/get-feed-without-amsterdam.json` и отключен через `@Disabled`;
- `./gradlew :rfr-e2e:test` (пробы) и `./gradlew e2e` зеленые.

Если что-то не сходится, сверьтесь с бандлом или записью занятия, иначе задачи могут не лечь на ваш код.

## Базовая часть

### Б1. Стаб `GetFriends` в основном контексте и в сессии (1,5 ч)

**Образец с занятия:** `PhotoDeletionTest` подменяет ответ `GetFeed` файлом через `stubs.shouldReturnBody(...)`; `@Session(useStubs = true)` дает сессии свои стабы в `stubs()`. Стабы сессии на занятии ни один тест не использовал.

**Что сделать.** Подмените `GetFriends` и покажите, что стабы основного контекста и сессии не мешают друг другу.

1. Файл ответа `src/test/resources/gql/get-friends-with-stub-friend.json` — вкладка Friends с одним другом `gql_stub_friend`:

   ```json
   {
     "data": {
       "user": {
         "id": "7b1c4e52-9a3f-4d08-b6e1-2f5a8c9d0e13",
         "friends": {
           "edges": [
             {
               "node": {
                 "id": "c4f2a917-58e3-4b6d-9a01-e7d3b5c28f46",
                 "username": "gql_stub_friend",
                 "firstname": null,
                 "surname": null,
                 "avatar": null,
                 "location": {"code": "ru", "name": "Russian Federation", "flag": "", "__typename": "Country"},
                 "friendStatus": "FRIEND",
                 "__typename": "User"
               },
               "__typename": "UserEdge"
             }
           ],
           "pageInfo": {"hasPreviousPage": false, "hasNextPage": false, "__typename": "PageInfo"},
           "__typename": "UserConnection"
         },
         "__typename": "User"
       }
     }
   }
   ```

2. Тесты в `test/people/GqlStubsIsolationTest`:

   ```java
   @Test
   void sessionStubStaysInSession(Page page, @User(friends = 1) TestUser alice,
       @Session(useStubs = true) @User(friends = 1) UserSession bob);

   @Test
   void mainStubStaysInMainContext(Page page, GqlStubs stubs, @User(friends = 1) TestUser alice,
       @Session(useStubs = true) @User(friends = 1) UserSession bob);
   ```

   - `sessionStubStaysInSession`: стаб регистрирует сессия через `bob.stubs().orElseThrow().shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json")`. Bob на вкладке Friends видит только `gql_stub_friend`, Alice в основном контексте — своего настоящего друга.
   - `mainStubStaysInMainContext`: наоборот, стаб регистрирует параметр `GqlStubs`. Alice видит `gql_stub_friend`, Bob — своего настоящего друга.
   - Проверка в обоих контекстах — `table().checkThatPeople(List.of(...))`: она различает подмену и настоящий ответ, а пустая таблица или скрытый индикатор загрузки — нет.

   ```mermaid
   flowchart LR
     MS[GqlStubs из параметра] --> MC[контекст Alice]
     SS["GqlStubs из bob.stubs()"] --> SC[контекст Bob]
   ```

   Стаб — обработчик на своем `BrowserContext`, поэтому запросы другого контекста до него не доходят.

3. Пробы в `jupiter/probe/GqlStubsExtensionTest` по образцу `SessionExtensionTest`, мишени — отдельные классы верхнего уровня с `@ProbeTarget`:

   | Проба | Мишень | Ожидание |
   |---|---|---|
   | `twoMainStubsFailTest` | тест с двумя параметрами `GqlStubs` | падает с `ParameterResolutionException` |
   | `twoMainStubsPointToSessionStubs` | та же | сообщение подсказывает `@Session(useStubs = true)` |
   | `sessionStubsFollowUseStubs` | `@Session GuestSession` и `@Session(useStubs = true) GuestSession` | у первой `stubs()` пустой, у второй нет |
   | `stubsOfBothContextsCloseCleanly` | стабы в основном контексте и в сессии | тест завершается без ошибок в `close()` |

**Готово, когда:** новые тесты зеленые три прогона подряд, пробы зеленые.

### Б2. Ошибка бэкенда на Add (1 ч)

**Образец с занятия:** метод `GqlStubs.error(operation, type, text)` и пример со слайда — ошибка `BAD_REQUEST` на `FriendshipAction`. Метод написан, но ни один тест его не использует.

Фронт показывает текст сервера только для классификаций `BAD_REQUEST` и `NOT_FOUND`, для остальных — свой общий текст «Can not send invitation» (`rfr-gql-client/src/api/graphqlError.ts`).

**Что сделать.**

```java
// Notification — общий текст фронта
INVITATION_NOT_SENT("Can not send invitation"),

// Snackbar — для текста, который пришел с сервера и заранее неизвестен
@Step("Проверить уведомление с текстом сервера: {text}")
public Snackbar checkThatShown(String text);

// PeoplePage — по образцу checkThatNotification(Notification)
public PeoplePage checkThatNotification(String text);

// test/people/FriendshipActionErrorTest
@Test
void badRequestShowsServerText(Page page, GqlStubs stubs, @User TestUser erin, @User TestUser frank);
@Test
void internalErrorShowsFrontText(Page page, GqlStubs stubs, @User TestUser grace, @User TestUser heidi);
```

Сценарий обоих тестов: стаб `error("FriendshipAction", тип, текст)`, вход первым пользователем через `PeopleLogin.open`, вкладка All people, поиск второго, Add.

- `badRequestShowsServerText`: текст сервера случайный (`"Invitation to " + frank.username() + " refused " + UUID.randomUUID()`), snackbar показывает ровно его.
- `internalErrorShowsFrontText`: snackbar показывает `Notification.INVITATION_NOT_SENT`, а не текст сервера.
- В обоих после ошибки строка второго пользователя в статусе `FriendStatus.NOT_FRIEND`.

**Готово, когда:** оба теста зеленые; `git grep -n '"Can not send invitation"' rfr-e2e/src` находит только `Notification`.

### Б3. Частичная подмена ответа по JSON Path (2 ч)

**Образец с занятия:** `StubbedOperation` и `GqlStubs.shouldReturnBody`: для своей операции отвечает подменой (`route.fulfill`), чужую отдает дальше (`route.fallback()`).

`shouldReturnBody` подменяет ответ целиком, и файл надо поддерживать вручную при каждом изменении схемы. Часто тесту нужно поменять одно поле настоящего ответа.

**Что сделать.** Брат `StubbedOperation`, который берет настоящий ответ и меняет в нем одно значение.

```groovy
// rfr-e2e/build.gradle
testImplementation "com.jayway.jsonpath:json-path"
```

```java
public final class PatchedOperation implements GqlOperation {
  public PatchedOperation(String operation, String path, Object value);
  @Override public void accept(Route route);
}

// GqlStubs
@Step("Подменить в ответе GraphQL-операции {operation} значение {path} на {value}")
public GqlStubs shouldPatchBody(String operation, String path, Object value);
```

- `accept`: для своей операции (`new GqlRequest(route.request()).matches(operation)`) — `APIResponse response = route.fetch()`, замена значения, `route.fulfill(new Route.FulfillOptions().setResponse(response).setBody(patched))`: статус и заголовки остаются настоящими. Чужая операция — `route.fallback()`.
- Замена: `JsonPath.parse(body).set(path, value).jsonString()`. Библиотека json-path по умолчанию работает на json-smart, поэтому конфликта с Jackson 3 в проекте нет.
- Fail fast: если путь не нашел ни одного значения, запрос отменяется (`route.abort()`), а тест падает с сообщением, в котором есть операция и путь. Проверка «нашел ли путь что-нибудь»:

  ```java
  List<String> found = JsonPath.using(Configuration.defaultConfiguration()
          .addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS))
      .parse(body)
      .read(path);
  ```

```mermaid
flowchart LR
  Q[запрос /graphql] --> M{своя операция?}
  M -- нет --> FB[fallback]
  M -- да --> F[fetch] --> P{путь нашел значение?}
  P -- да --> FL[fulfill с подменой]
  P -- нет --> AB[abort, тест падает]
```

Затем доменная проверка числа лайков по правилу 23:

```java
// MockPhoto — четвертое поле из моков
public int likes();

// PhotoCard — было checkThatLikes(String); теперь число, текст "1 like" / "N likes" строит сам метод,
// проверка кнопки like и текста — в одном assertAll
public PhotoCard checkThatLikes(int likes);
```

Тест `test/travels/FeedLikesPatchTest`:

```java
@Test
void patchedLikesStayOnTheirCard(Page page, GqlStubs stubs, @User TestUser user);
```

- подмените число лайков карточки Paris на случайное (`ThreadLocalRandom.current().nextInt(11, 9973)`), путь — `"$.data.feed.photos.edges[?(@.node.description == '" + MockPhoto.PARIS.description() + "')].node.likes.total"`. Карточка выбирается фильтром по описанию, а не индексом: порядок ленты тест не проверяет;
- карточка Paris показывает новое число, соседняя карточка New York — свое настоящее `MockPhoto.NEW_YORK.likes()`.

Обновите строку пакета `network` в `rfr-e2e/README.md`.

**Готово, когда:** тест зеленый, `MyTravelsMockTest` после перехода на `checkThatLikes(int)` тоже зеленый, в тестах нет `new PatchedOperation`.

## AI в базовой части

Б1 и Б3 отдайте на ревью subagent'у `test-reviewer` (`.claude/agents/test-reviewer.md`, skill `rfr-test-review`). Промпт:

> Проверь diff ветки относительно `v3/l07-pw-checks-network-live` по skill `rfr-test-review`. Отдельно ответь: кто владеет стабами сессии и основного контекста; когда снимается каждый стаб; может ли стаб одного контекста попасть в другой; что происходит с запросом, если `PatchedOperation` упал внутри обработчика; какие зависимости появились у пакета `network`.

Каждое замечание проверьте запуском или строкой кода, исправьте подтвержденные и запишите неверные с причиной.

## Задачи со звездочкой

1. **⭐ Красная проверка изоляции.** Временно создайте стабы сессии на основном контексте (в `SessionExtension` вместо контекста сессии передайте `BrowserContextExtension.getOrCreateBrowserContext(context)`). Оба теста Б1 должны упасть. Приложите сообщения и откатите правку через `git revert`.
2. **⭐ Порядок закрытия.** Поменяйте местами в `close()` фикстуры сессии снятие стабов и закрытие контекста. Падает ли проба `stubsOfBothContextsCloseCleanly`? Если нет, объясните почему и чем тогда доказан порядок из правила 6 skill `rfr-test-review`.
3. **⭐ Сбой внутри обработчика.** Сейчас запрос отменяется только когда путь ничего не нашел. Сделайте так, чтобы любой сбой в `PatchedOperation` (невалидный JSON, ошибка `fetch`) отменял запрос и называл операцию и путь, а не оставлял запрос висеть. Красная проверка — путь с опечаткой.
4. **⭐ Выбор библиотеки.** Сравните json-path с альтернативой на Jackson (например, `JsonNode` с JSON Pointer): что умеет фильтр `[?(...)]`, что нет, какая совместимость с Jackson 3. Вывод — в PR.
5. **⭐ Удержание ленты.** По образцу `PeopleLoaderTest` удержите `GetFeed` через `hold`. Через Playwright MCP выясните, что лента показывает, пока ответа нет, и проверьте это состояние, а после `release()` — карточки. Если у ленты нет видимого состояния загрузки, опишите это как баг фронта.

## Как сдать

PR в ваш форк. В описании: промпт и ответ `test-reviewer`, список исправлений по нему, что сделал агент и что вы руками.

Проверяем: `./gradlew :rfr-e2e:test` — пробы зеленые; `./gradlew e2e` зеленый; новые тесты зеленые три прогона подряд.
