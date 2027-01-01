# Урок 3. Предусловия JUnit и вкладки People

Выполнены **Б1–Б4 и все четыре задания со звёздочкой**. [CI прошёл](https://github.com/menand/rfr/actions/runs/50516228881). После тестов в MySQL осталось 0 тестовых аккаунтов, профилей и связей.

## Базовая часть

### Б1. Исходящие приглашения

`@User(outcomeInvitations = 2)` создаёт двух приглашённых через `SingleUserFixture`. Основной пользователь отправляет обе заявки со статусом `PENDING`, а тест получает адресатов через `user.outcomeInvitations()`.

[`UserRequest`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/data/UserRequest.java) принимает аннотацию `User`, проверяет все три счётчика до создания данных и собирает дерево фикстур. В `UserExtension` остался один вызов `new UserRequest(user).fixture()`. После рефакторинга из ⭐ 2 исходящие заявки обслуживает общий декоратор.

### Б2. Две мишени в UserExtensionTest

В [`UserExtensionTest`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/jupiter/probe/UserExtensionTest.java) обе мишени помечены `@ProbeTarget` и запускаются через EngineTestKit.

- `OutcomeInvitation` проверяет направление заявки и статус `PENDING` во время теста. После закрытия Store проверяет отсутствие связей по сохранённому ID приглашённого и отсутствие профиля по логину.
- `NegativeOutcomeInvitations` проверяет отказ до создания пользователя при отрицательном счётчике.

**Красная проверка Б2.** Удаление связей выполняет `ApiProfile.delete()` при закрытии каждой из сторон. В изолированных копиях базового `UserWithOutcomeInvitationsFixture` и итогового `UserWithRelationsFixture` отложили очистку до завершения JVM. При проверке в БД оставалась исходящая заявка. Одна и та же мишень обнаружила её в обоих вариантах.

```text
outcomeInvitationIsPendingUntilTestEnds -> org.opentest4j.AssertionFailedError: Outgoing invitation was not removed after the test ==> expected: <false> but was: <true>
```

С обычным `close()` проверка прошла до и после поломки. Для `outcomeInvitations = -1` отдельный контрольный прогон подтвердил `IllegalArgumentException` и ноль вызовов `SingleUserFixture.create()`.

### Б3. Девять тестов вкладок People

На каждой вкладке три теста. Первый проверяет точный состав при наличии постороннего пользователя с такой же связью, второй проверяет действия без нажатия кнопок, третий — сообщение `There are no users yet` и отсутствие строк.

| Класс | Кто виден | Действия и статус |
|---|---|---|
| [`FriendsTabTest`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/test/people/FriendsTabTest.java) | Только друг основного пользователя | Remove |
| [`IncomeInvitationsTabTest`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/test/people/IncomeInvitationsTabTest.java) | Только отправитель входящей заявки | Accept, Decline |
| [`OutcomeInvitationsTabTest`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/test/people/OutcomeInvitationsTabTest.java) | Только получатель исходящей заявки | Waiting..., Cancel |

[`PeopleLogin`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/test/people/PeopleLogin.java) выполняет вход через UI. [`PeoplePage`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/ui/page/PeoplePage.java) дожидается ответа GraphQL для выбранной вкладки, чтобы тест не принял загрузку за пустой список.

### Б4. Навык rfr-test-data и проверка в новой сессии

[`rfr-test-data`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/.claude/skills/rfr-test-data/SKILL.md) содержит семь базовых правил и правило для пула из ⭐ 1. В правиле 3 учтён общий декоратор из ⭐ 2. Claude Code и Codex используют один файл.

**Ответ агента в новой сессии, кратко**

> По правилу 2 в базовом варианте при двух приглашённых первым закрывался первый созданный. В итоговом декораторе `related.reversed()` исправляет порядок. В обоих вариантах приглашённый попадает в список до `create()`, а `origin` закрывается последним.
>
> По правилу 3 `UserRequest` переиспользует общий декоратор. `Relation.OUTCOME_INVITATION` сохраняет направление от основного пользователя к приглашённому, статус `PENDING` и список `outcomeInvitations`. Правила 1 и 4–6 соблюдены через `TestUser.unique()`, явное создание профиля и удаление по ключам. По правилу 7 мишень `OutcomeInvitation` проверяет связь и очистку. Правило 8 о пуле здесь неприменимо.

## Задания со звёздочкой

### ⭐ 1. Пул заранее заведённых пользователей

[`UsersQueueExtension`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/jupiter/extension/UsersQueueExtension.java) сохраняет фикстуру в Store до `create()`. [`StaticUserFixture`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/data/StaticUserFixture.java) берёт одного из трёх пользователей из общей потокобезопасной очереди с таймаутом две секунды. При закрытии возвращает только взятого пользователя и не удаляет данные из БД.

[`UsersQueueExtensionTest`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/jupiter/probe/UsersQueueExtensionTest.java) проверяет четыре последовательные выдачи, возврат конкретного пользователя после падения и восстановление пула после таймаута. Правила пула добавлены в оба навыка.

### ⭐ 2. Один декоратор вместо трёх

[`UserWithRelationsFixture`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/data/UserWithRelationsFixture.java) заменяет `UserWithFriendsFixture`, `UserWithIncomeInvitationsFixture` и `UserWithOutcomeInvitationsFixture`. [`Relation`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/rfr-e2e/src/test/java/io/student/rangiffler/data/Relation.java) задаёт направление связи, статус и список в `TestUser` для `FRIEND`, `INCOME_INVITATION` и `OUTCOME_INVITATION`.

Порядок закрытия проверили отдельным запуском с двумя приглашёнными. Если основной пользователь имеет номер 0, базовый вариант закрывал пользователей в порядке `1, 2, 0`, итоговый — `2, 1, 0`.

### ⭐ 3. Проверки, которые проходили вхолостую

На временной копии без `Store.put` в `UserExtension` все пять исходных проверок из `v3/l03-junit-live` проходили.

| Проверка | Какую запись должна была проверить |
|---|---|
| `accountIsRemovedAfterTest` | Аккаунт основного пользователя в auth |
| `profileIsRemovedAfterTest` | Профиль основного пользователя в API |
| `friendProfileIsRemovedAfterTest` | Профиль друга |
| `inviterProfileIsRemovedAfterTest` | Профиль отправителя входящей заявки |
| `profileIsRemovedAfterFailedTest` | Профиль пользователя после намеренного падения |

Без `put` фикстура создаёт данные, но `resolveParameter` не находит её в Store. Тело мишени не выполняется, и `TestReporter` не публикует логины. Чтение отсутствующего ключа возвращало `null`. Условие SQL `username = NULL` не выбирает строк, поэтому `exists()` возвращал `false` даже при оставшихся в БД данных.

Теперь проверяем успешное выполнение `Observed` и причину ожидаемого сбоя `Failing`. До обращения к БД требуем непустое значение конкретного ключа. После исправления все пять проверок падают без `put`. Временные поломки проверялись отдельно от рабочего кода, с очисткой данных при завершении JVM.

**Вывод для `Observed` и `Failing` без `Store.put`**

```text
Observed / testWithUserSucceeds -> Test with @User did not succeed ==> expected: <1> but was: <0>
Failing / profileIsRemovedAfterFailedTest -> Probe did not publish any entries ==> expected: <false> but was: <true>
```

### ⭐ 4. Правило из подтверждённого замечания ревьюера

Замена ключа `username` на `wrongKey` оставляла проверку очистки зелёной, хотя логин из отчёта получить было невозможно. После исправления тест падает с `Missing probe entry: username` до обращения к БД.

В [`rfr-test-review`](https://github.com/menand/rfr/blob/21a09811de4d48513c570104344a8ab7ab95a230/.claude/skills/rfr-test-review/SKILL.md) добавлено **правило 10**. Перед проверкой удаления нужно подтвердить ожидаемый исход мишени и получить непустое значение конкретного ключа. Для проверки связей после удаления профиля нужно заранее сохранить его ID.

## Ревью Б1 и Б2

`test-reviewer` сравнил рабочее дерево с `v3/l03-junit-live`, включая новые файлы. Дефектов владения ресурсами не выявлено. Store получает корневую фикстуру до создания данных. Декоратор регистрирует дочерние фикстуры до их создания и закрывает их в обратном порядке перед основной. Браузерными ресурсами управляет `@UsePlaywright`.

- Замечание о пропущенном ключе закрыто в ⭐ 4.
- В запросе `count-friendship.sql` поиск по логинам зависит от существования обоих профилей. Для проверки очистки исходящей заявки сохраняем ID приглашённого во время теста и затем ищем связи напрямую по ID.
- При задержке ответа `GetInvitations` на 1,2 секунды непустая вкладка временно показывала пустое состояние. После исправления проверка отклоняет и непустой ответ с задержкой, и GraphQL-ошибку с HTTP 200.

Отклонённых замечаний нет.

## Результаты проверок

- `./gradlew :rfr-e2e:test` дважды — по 21 успешной проверке, 12 мишеней пропущены при прямом запуске.
- `./gradlew e2e --tests '*TabTest'` дважды — по 9 успешных сценариев.
- `./gradlew e2e` — все 23 сценария прошли.
- Без возврата пользователя в очередь прошли только три из четырёх последовательных тестов.
- Итоговые `SELECT` по префиксу `rfr_` вернули 0 аккаунтов в `rangiffler-auth.user`, 0 профилей в `rangiffler-api.user` и 0 связей с их участием в `rangiffler-api.friendship`.

## Кто что сделал

- **Вручную** я сверил состав домашки с заданием курса, указал на пропущенные требования и передал актуальную редакцию README. Код вручную в этой сессии не менял.
- **Codex** реализовал фикстуры, расширения и тесты, обновил навыки, выполнил прогоны, проверил замечания и очистку БД. Отдельный агент проверил декоратор по `rfr-test-data`, а `test-reviewer` провёл ревью Б1 и Б2.
