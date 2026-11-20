# Домашнее задание к занятию 03. JUnit 6 — lifecycle, Store, @User, предусловия

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Публичный API классов задан заранее, придумывать его не нужно. Объем — около 4,5 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Код занятия

Бандлы предыдущих занятий уже применены. Подтяните код занятия из бандла `rfr-l03.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

```bash
git fetch ./rfr-l03.bundle v3/l03-junit-live:v3/l03-junit-live
git switch -c hw/03-junit-live v3/l03-junit-live
```

## Базовая часть

### Б1. Исходящие приглашения — третий декоратор (1 ч)

**Образец с занятия:** `UserWithIncomeInvitationsFixture` — декоратор `UserFixture`, который создает `count` пользователей, каждый из них приглашает основного (`Friendship(invitee, user, PENDING)`), и закрывает их перед основным.

**Что сделать.** То же самое в обратную сторону: основной пользователь сам отправил приглашения. Тест пишет `@User(outcomeInvitations = 2)` и получает пользователя с двумя исходящими заявками.

```java
// @User
int outcomeInvitations() default 0;

// TestUser — новый компонент и метод по образцу withIncomeInvitations
List<TestUser> outcomeInvitations
public TestUser withOutcomeInvitations(List<TestUser> users);

// новый декоратор
public final class UserWithOutcomeInvitationsFixture implements UserFixture {
  public UserWithOutcomeInvitationsFixture(UserFixture origin, int count);
  public TestUser user();
  public void create();
  public void close();
}

// UserRequest
public record UserRequest(int friends, int incomeInvitations, int outcomeInvitations) {
  public UserRequest(User user);   // вторичный конструктор, делегирует в канонический
  public UserFixture fixture();
}
```

Отличия от образца:

- приглашенные создаются через `SingleUserFixture`, связь — `new Friendship(user, invitee, FriendshipStatus.PENDING)`: requester — основной пользователь;
- `UserRequest` проверяет, что счетчик не отрицательный, как для двух других, и в `fixture()` оборачивает фикстуру третьим декоратором;
- вторичный конструктор `UserRequest(User user)` берет все счетчики из аннотации. В `UserExtension` меняется одна строка: `new UserRequest(user).fixture()`. Со вторичным конструктором следующие атрибуты `@User` уже не трогают `UserExtension`.

`SingleUserFixture` и другие декораторы не меняются.

Цепочка для `@User(friends = 1, outcomeInvitations = 1)`:

```mermaid
flowchart LR
  O[UserWithOutcomeInvitationsFixture] -->|origin| F[UserWithFriendsFixture] -->|origin| S[SingleUserFixture]
```

Каждый декоратор в `create()` сначала вызывает `origin.create()`, потом создает своих пользователей; в `close()` — наоборот.

**Готово, когда:** `./gradlew :rfr-e2e:test` зеленый, код компилируется без изменений в старых декораторах.

### Б2. Две мишени в `UserExtensionTest` (1 ч)

**Образец с занятия:** мишени `Observed` и `NegativeFriends` в `jupiter/probe/UserExtensionTest`: мишень публикует то, что видела во время теста, а проверка через EngineTestKit сравнивает это с базой после теста.

**Что сделать.** Две мишени того же вида для `outcomeInvitations`:

| Мишень | Проверки |
|---|---|
| `OutcomeInvitation` с `@User(outcomeInvitations = 1)` | во время теста в базе есть `Friendship(user, invitee, PENDING)`; после теста нет ни связи, ни профиля приглашенного |
| `NegativeOutcomeInvitations` с `@User(outcomeInvitations = -1)` | тест падает с `IllegalArgumentException`, а пользователь не создан |

Мишени помечены `@ProbeTarget` и не выполняются вне `UserExtensionTest`.

**Готово, когда:** `UserExtensionTest` зеленый без браузера. Красная проверка: уберите в `UserWithOutcomeInvitationsFixture.close()` удаление связи — проверка «после теста нет связи» падает. Откатите правку через `git revert`.

### Б3. Тесты вкладок People (2 ч)

**Образец с занятия:** `FriendshipPreconditionTest.incomeInvitationPreconditionIsVisible` — предусловие из `@User`, вход через UI, проверка на вкладке People.

**Что сделать.** По одному классу на вкладку в `test/people`. Сначала методы страниц:

```java
// PeoplePage — по образцу clickIncomeInvitations и checkThatPeople
public PeoplePage clickFriends();
public PeoplePage clickOutcomeInvitations();
public PeoplePage checkThatActionsOf(String username, String... actions);  // кнопки в строке пользователя
public PeoplePage checkThatNoUsers();                                       // текст "There are no users yet"

// test/people/PeopleLogin — вход и переход на People в одну строку
final class PeopleLogin {
  static PeoplePage open(Page page, TestUser user);
}
```

Тесты:

| Класс | Тест | Предусловие | Проверка |
|---|---|---|---|
| `FriendsTabTest` | `listsOnlyFriends` | основной `@User(friends = 1)` и посторонний `@User(friends = 1)` | на вкладке только друг основного, друга постороннего нет |
| | `friendOffersOnlyRemove` | `@User(friends = 1)` | у друга одна кнопка `Remove` |
| | `showsEmptyStateWithoutFriends` | `@User` | `checkThatNoUsers()` |
| `IncomeInvitationsTabTest` | `listsOnlyInviters` | основной и посторонний с `incomeInvitations = 1` | только свой приглашающий |
| | `invitationOffersAcceptAndDecline` | `@User(incomeInvitations = 1)` | кнопки `Accept` и `Decline` |
| | `showsEmptyStateWithoutInvitations` | `@User` | `checkThatNoUsers()` |
| `OutcomeInvitationsTabTest` | `listsOnlyInvitees` | основной и посторонний с `outcomeInvitations = 1` | только свой приглашенный |
| | `invitationIsWaitingAndCancellable` | `@User(outcomeInvitations = 1)` | `Waiting...` и кнопка `Cancel` |
| | `showsEmptyStateWithoutInvitations` | `@User` | `checkThatNoUsers()` |

Кнопки только проверяются, не нажимаются. Предусловия минимальные: одна связь, а не пять пользователей на тест. Методы страниц — по skill `rfr-page-objects`.

**Готово, когда:** `./gradlew e2e --tests '*TabTest'` зеленый два раза подряд, после прогона `SELECT` по `rfr_%` в `friendship` и в `user` обеих схем возвращает 0.

### Б4. Skill `rfr-test-data` v1 с агентом (30 мин)

**Образец с занятия:** skill `rfr-test-review` — короткий чек-лист правил, по которому агент пишет и ревьюит код.

**Что сделать.** Попросите агента создать `.claude/skills/rfr-test-data/SKILL.md` (не длиннее 30 строк). Промпт:

> Создай skill `.claude/skills/rfr-test-data/SKILL.md` по образцу `.claude/skills/rfr-test-review/SKILL.md`: YAML-заголовок с `name` и `description`, затем нумерованные правила, по одному предложению и короткое «почему». `description` — когда применять: тестовые данные и предусловия rfr-e2e, `@User`, `UserRequest`, декораторы `UserFixture`, объекты строк `data/db`, SQL в `src/test/resources/sql`. Правила:
> 1. Данные теста уникальны: username с префиксом `rfr_` и случайной частью.
> 2. Данными владеет дерево декораторов: кто создал, тот и удаляет, в обратном порядке.
> 3. Новое предусловие — новый декоратор `UserFixture`; существующие декораторы не меняются.
> 4. SQL только в объектах строк `data/db` и файлах `src/test/resources/sql`, не в тестах и не в extension'ах.
> 5. Профиль `rfr-api` создается явно (`ApiProfile`), а не появляется сам при первом входе.
> 6. Никаких широких `DELETE`/`TRUNCATE`: удаляется только то, что создал тест.
> 7. Каждый атрибут `@User` покрыт мишенью в `UserExtensionTest`.
>
> Не придумывай правил сверх списка.

Затем в новой сессии попросите агента: «Проверь `UserWithOutcomeInvitationsFixture` по skill `rfr-test-data`» — и убедитесь, что он ссылается на правила.

**Готово, когда:** skill закоммичен, в PR — ответ агента.

## AI в базовой части

Попросите subagent `test-reviewer` проверить Б1 и Б2: «Проверь diff ветки относительно `v3/l03-junit-live` по skill `rfr-test-review`». Каждое замечание проверьте запуском или строкой кода: подтвержденные исправьте, неверные запишите в PR с причиной.

## Задачи со звездочкой

1. **⭐ Пул заранее заведенных пользователей.** Допустим, создавать пользователей на лету нельзя, и есть пул из трех заранее заведенных. Аннотация `@StaticUser` на параметре `TestUser` подключает `UsersQueueExtension`. Аналог `SingleUserFixture` — `StaticUserFixture implements UserFixture`: `create()` берет пользователя из общей очереди, `close()` возвращает в нее только взятого и ничего не удаляет из БД. Очередь `static`, одна на всю JVM, потокобезопасная; при пустой очереди `create()` ждет с таймаутом и падает с понятной ошибкой. Extension кладет фикстуру в Store до `create()`, поэтому пользователь возвращается и после упавшего теста. Пары username/password могут быть любыми, заводить их в стенде не нужно. Мишени в `UsersQueueExtensionTest`: «четыре теста подряд на пуле из трех зеленые», «после упавшего теста пользователь вернулся в очередь». Если делаете, добавьте правило про пул в `rfr-test-data` и `rfr-test-review`.
2. **⭐ Один декоратор вместо трех.** `UserWithFriendsFixture`, `UserWithIncomeInvitationsFixture` и `UserWithOutcomeInvitationsFixture` различаются статусом `Friendship`, направлением связи и методом `TestUser`. Вынесите различия в `enum Relation { FRIEND, INCOME_INVITATION, OUTCOME_INVITATION }` и замените три декоратора одним `UserWithRelationsFixture(origin, relation, count)`. Мишени `UserExtensionTest` остаются зелеными без изменений. Поправьте правило 3 в `rfr-test-data`: для новой связи достаточно нового значения enum.
3. **⭐ Проверки, которые зеленеют вхолостую.** На занятии часть проверок «после теста нет …» оставалась зеленой даже при убранном `put`. Найдите их, объясните в PR, почему они ничего не доказывают, и почините.
4. **⭐ Правило из ревью.** Превратите одно подтвержденное замечание `test-reviewer` в правило skill `rfr-test-review`.

## Как сдать

PR в ваш форк. В описании: вывод красной проверки из Б2, ответы агента из Б4 и `test-reviewer`, что сделал агент и что вы руками.

Проверяем: `./gradlew :rfr-e2e:test` ×2 и `./gradlew e2e --tests '*TabTest'` ×2; красная проверка «убрать `put`» — мишени `Observed`/`Failing` красные; `SELECT` по `rfr_%` в `friendship` и `user` обеих схем возвращает 0.
