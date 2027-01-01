## ДЗ 7. Доменные проверки и сеть

Ветка `home_work_7` создана от `home_work_6`. Коммит `7971dfa` переносит занятие из бандла. Выполнены Б1–Б3 и все пять заданий со звёздочкой из [условия](https://github.com/menand/rfr/blob/home_work_7/docs/lessons/07/homework/README.md).

## Б1. Стабы двух контекстов

В `sessionStubStaysInSession` Боб регистрирует файловый ответ и видит только `gql_stub_friend`. У Алисы в таблице только её друг из БД.

В `mainStubStaysInMainContext` ответ из файла получает Алиса. Пока она проверяет таблицу, Боб удерживает собственный `GetFriends`. После `release()` он видит друга из БД. Удержание важно для контрольного падения. Если бы у Боба не было активного обработчика, ошибка выбора контекста при создании его стабов осталась бы незаметной.

В обоих тестах `checkThatPeople` дожидается точного состава таблицы. По имени друга из БД или `gql_stub_friend` видно, какой ответ получил каждый пользователь. Поэтому отдельное ожидание `GetFriends` через `AwaitedGqlOperation` здесь избыточно. Во втором тесте запрос Боба удерживается, пока Алиса проверяет свою таблицу. Если ждать ответа при открытии вкладки Боба, ожидание завершится по таймауту, ведь `release()` вызывается позже.

Четыре пробы `GqlStubsExtensionTest` проверяют тип исключения для двух основных параметров, подсказку про `@Session(useStubs = true)`, оба значения флага и закрытие двух наборов обработчиков.

### ⭐1. Оба теста различают контексты

В `c312142` стабы сессии получили основной контекст из `BrowserContextExtension`. Упали оба теста. Коммит `fd8c4ce` отменяет подмену через `git revert`.

**`sessionStubStaysInSession`**. В таблице Боба нет подставленного друга.

```text
org.opentest4j.MultipleFailuresError: Состав таблицы People не соответствует списку [gql_stub_friend] (1 failure)
    org.opentest4j.AssertionFailedError: Locator expected to be visible
Error: element(s) not found
```

**`mainStubStaysInMainContext`**. Запрос Боба ушёл без удержания. Проверка не нашла индикатор загрузки.

```text
org.opentest4j.AssertionFailedError: Locator expected to be visible
Error: element(s) not found
  - Assert "isVisible" getByRole(AriaRole.TABPANEL).getByRole(AriaRole.PROGRESSBAR, new Locator.GetByRoleOptions().setName("Loading users").setExact(true)) with timeout 5000ms
```

### ⭐2. Порядок закрытия

При перестановке шагов в `GuestSessionFixture.close()` проба `stubsOfBothContextsCloseCleanly` упала. В мишени есть зарегистрированный обработчик, поэтому после закрытия контекста Playwright 1.63 пытается выполнить `unroute` на закрытом объекте. Проба теперь выводит причину падения мишени. После возврата исходного порядка она проходит.

```text
Caused by: org.junit.platform.commons.JUnitException: Failed to close extension context
Caused by: com.microsoft.playwright.impl.TargetClosedError
Target page, context or browser has been closed
    at com.microsoft.playwright.impl.BrowserContextImpl.unroute(BrowserContextImpl.java:742)
    at io.student.rangiffler.network.GqlStubs.close(GqlStubs.java:47)
```

Эксперимент проверяет гостевую фикстуру. В обеих фикстурах `TearDown.run()` выполняет в порядке регистрации сначала снятие стабов, затем закрытие контекста. Если первый шаг выбросит исключение, второй всё равно выполнится.

Автономный `GqlStubsCleanupTest` имитирует сбой первых двух вызовов `unroute()` из трёх. До исправления очистка останавливалась после первого вызова. Теперь `GqlStubs.close()` пытается снять все три обработчика, затем выбрасывает первую ошибку со второй в `suppressed`.

## Б2. Ошибки Add

Для `BAD_REQUEST` тест передаёт уникальную строку с именем адресата и UUID. Перегрузка `Snackbar.checkThatShown(String)` проверяет её целиком внутри `alert`. Для `INTERNAL_ERROR` сервер возвращает случайный UUID, а UI показывает `Notification.INVITATION_NOT_SENT`. Оба сценария проверяют статус адресата `NOT_FRIEND` после появления уведомления. Общая фраза фронтенда встречается только в `Notification`.

## Б3. Частичная подмена ответа

`FeedLikesPatchTest` выбирает фото по описанию. Для Парижа тест подставляет случайное число лайков от 11 до 9972, исключая кратные десяти. У Нью-Йорка должен остаться один лайк. `PhotoCard` проверяет кнопку и подпись в одном `assertAll`. Единственное и множественное число проверяются на разных карточках.

### ⭐3. Ошибка в обработчике

В `5a66a33` последнее поле пути заменено на `totla`. Тест упал при обработке ответа. В Playwright trace записан вызов `Route.abort`. Коммит `5b544dd` возвращает исходный путь через `git revert`.

```text
java.lang.IllegalStateException: Cannot patch GetFeed at $.data.feed.photos.edges[?(@.node.description == 'Париж!')].node.likes.totla
Caused by: java.lang.IllegalArgumentException: JSON Path matched no values
```

### ⭐4. Почему JsonPath

| Вариант | Как найти Париж | Совместимость |
|---|---|---|
| Jayway JsonPath | Фильтр `[?(@.node.description == 'Париж!')]` выбирает все совпадения независимо от порядка. Перед `set` проверяем, что есть хотя бы одно совпадение. | Gradle выбрал `json-path:2.10.0` и `json-smart:2.6.0`. Используется стандартный провайдер json-smart. |
| Jackson 3, `JsonNode.at` и JSON Pointer | Путь `/data/feed/photos/edges/1/node/likes/total` зависит от индекса. Для поиска по описанию пришлось бы обходить массив и менять найденный узел. | Достаточно имеющегося `jackson-databind:3.1.5`. |

Синтаксис JSON Pointer задаёт для массива числовой индекс. Фильтры по содержимому поддерживает JsonPath. [RFC 6901, раздел 4](https://datatracker.ietf.org/doc/html/rfc6901#section-4) · [Операторы JsonPath](https://github.com/json-path/JsonPath/blob/json-path-2.10.0/README.md#operators)

Ответ разбирается один раз через Jackson 3 в обычные Java-коллекции. Это позволяет отклонить невалидный JSON до замены. JsonPath работает с тем же объектом. Стандартный провайдер библиотеки сериализует результат. [Провайдеры JsonPath](https://github.com/json-path/JsonPath/blob/json-path-2.10.0/README.md#jsonprovider-spi)

Проверка `javap` показала, что `JacksonJsonProvider` в выбранной версии принимает `com.fasterxml.jackson.databind.ObjectMapper` из Jackson 2. Этот адаптер не подключён. В проекте используется `tools.jackson` из Jackson 3.

## ⭐5. Загрузка ленты

Через Playwright MCP после входа через UI удержали `GetFeed`. Под заголовком Photos в дереве доступности не было индикатора. В `PhotoContainer` уже отрисовывались восемь визуальных заглушек MUI. Контейнер получил роль `progressbar` и имя `Loading photos`. Повторный замер в MCP показал восемь блоков размером 244 × 264 пикселя в проверенном окне. После ответа индикатор исчез, появились четыре `article`.

`MyTravelsMockTest.feedShowsLoaderUntilPhotosArrive` проверяет видимость индикатора и отсутствие карточек до `release()`. После этого проверяет исчезновение индикатора и точный состав четырёх фотографий. Размеры блоков и классы MUI в тест не входят.

<details>
<summary>Ревью Б1 и Б3, замечание и исправление</summary>


### Запрос к `test-reviewer`

> Проверь diff ветки относительно `v3/l07-pw-checks-network-live` по skill `rfr-test-review`. Отдельно ответь: кто владеет стабами сессии и основного контекста; когда снимается каждый стаб; может ли стаб одного контекста попасть в другой; что происходит с запросом, если `PatchedOperation` упал внутри обработчика; какие зависимости появились у пакета `network`.

Ревьюер получил диапазон `v3/l07-pw-checks-network-live..628840b`, границу изменений ДЗ `7971dfa` и информацию о доступности БД и стенда. Прогоны выполнял основной агент.

### Ответ `test-reviewer`

**Подтверждено запуском** по результатам основного агента. Оба теста изоляции упали при переносе стабов сессии на основной контекст. Обратный порядок закрытия вызвал `TargetClosedError` в `unroute`. В XML красного прогона путь `likes.totla` привёл к `Cannot patch GetFeed` с полным путём и причиной `JSON Path matched no values`.

**По чтению кода** найдено одно замечание в `PatchedOperation.java:29–42`. Если одновременно падают подмена и `dispose()`, исключение из `finally` скрывает первичную причину. Для воспроизведения нужен двойник `APIResponse` с невалидным JSON и ошибкой в `dispose()`. Стоит сохранить ошибку очистки в `suppressed`.

- Основные `Page` и `BrowserContext` создаёт и закрывает `@UsePlaywright`. `GqlStubsExtension` сохраняет основные стабы в Store метода. Store вызывает `close()` до закрытия контекста.
- `SessionExtension` создаёт отдельный контекст, передаёт его и необязательные стабы фикстуре в Store до входа через UI. Фикстура сначала снимает обработчики, затем закрывает контекст со страницей. Каждый `GqlStubs` регистрирует и снимает только свои обработчики в собственном контексте. В другой контекст они не попадают.
- `UserExtension` сохраняет корень `UserRequest.fixture()` до `create()`. `UserWithRelationsFixture` закрывает друзей в обратном порядке, затем основной `SingleUserFixture`. Удаляются связи по ID, профиль и аккаунт.
- `PatchedOperation` отдаёт чужую операцию через `fallback()`, освобождает ответ `fetch()` через `dispose()`, при `RuntimeException` вызывает `abort()` и сообщает операцию и путь. Ошибка `abort()` сохраняется в `suppressed`. Добавлена `com.jayway.jsonpath:json-path`, Jackson 3 уже был. Из пакетов проекта `network` зависит только от `config`.

**Не проверено** самостоятельно не перезапускал Gradle и не моделировал одновременный сбой подмены и очистки. Иных дефектов Б1 и Б3 в `628840b` не обнаружил.

### Проверка замечания и исправление

Замечание подтверждено. Временная проба передала невалидное тело `{"a":2,}` и выбросила исключение из `dispose()`. До исправления в качестве причины оставалась только ошибка очистки, а список `suppressed` был пуст.

В `e7d58e0` освобождение ответа перенесено в `try-with-resources`. Первичной остаётся ошибка разбора JSON. Исключения очистки и отмены сохраняются в `suppressed`. Неверных замечаний нет.

На двойниках Playwright проверены шесть случаев. Для чужой операции выполняется только `fallback`. Ошибка `fetch` приводит к `abort`. При отсутствующем пути и невалидном JSON после чтения тела выполняются `dispose` и `abort`. Ещё две проверки моделировали сбой `dispose` либо `abort` одновременно с ошибкой JSON. До исправления прошли пять из шести, после него все шесть. Временные двойники в ветку не включены.

</details>

## Участие в работе

Codex внёс изменения, исследовал загрузку ленты через Playwright MCP, провёл контрольные эксперименты, проверил замечание и запустил тесты. Отдельный агент `test-reviewer` выполнил ревью без правок. Задание и ветку-основу указал автор. Автор не сообщал о ручных прогонах.

## Проверки

Десять новых браузерных тестов прошли три запуска подряд в Chromium. В каждом отчёте совпадают имена шести сценариев и четырёх проб. Пропусков и падений нет.

```bash
./gradlew e2e --tests '*GqlStubs*Test' --tests '*FriendshipActionErrorTest' \
  --tests '*FeedLikesPatchTest' --tests '*MyTravelsMockTest.feedShowsLoaderUntilPhotosArrive'
```

Отдельный прогон `./gradlew :rfr-e2e:test --tests '*UserExtensionTest'` прошёл все 19 проверок с MySQL. Они также входят в `dbTest`.

| Задача полного прогона | Прошли | Пропущены |
|---|---:|---:|
| `:rfr-e2e:test` | 55 | 0 |
| `:rfr-e2e:dbTest` | 19 | 0 |
| `e2e` | 55 | 1 |

Единственный пропуск — отключённый в бандле `PhotoDeletionTest`. Удаление пока не реализовано в API. Линтер и сборка фронтенда прошли. Vite предупредил о размере основного JS-файла.

При повторном запуске с `-Drfr.viewportWidth=390 -Drfr.viewportHeight=844` все десять новых тестов прошли, включая обе проверки изоляции и оба сценария ошибки Add.
