# rfr-e2e

E2E-тесты Rangiffler: JUnit 6.1.3, Playwright Java 1.63 (`@UiTest`), Allure 3, `JdbcClient` для фикстур.

## Запуск

```bash
./gradlew :rfr-e2e:installPlaywright                      # браузер из rfr.browser, по умолчанию Chromium
./gradlew :rfr-e2e:test                                   # автономные тесты без стенда
./gradlew :rfr-e2e:dbTest                                 # проверки с тегом db на MySQL
./gradlew :rfr-e2e:test --tests '*UserExtensionTest'      # проверки JUnit без браузера
./gradlew :rfr-e2e:test --tests '*UsersQueueExtensionTest' # пул без БД и браузера
./gradlew :rfr-e2e:test --tests '*SuiteExtensionTest'     # жизненный цикл запуска JUnit
./gradlew :rfr-e2e:test --tests '*ExtendWithPlacesTest*'  # примеры регистрации расширений
./gradlew :rfr-e2e:e2e --tests '*TabTest'                # вкладки People
./gradlew e2e --tests '*SessionExtensionTest'             # проверки сессий на стенде
./gradlew e2e --tests '*ThemeExtensionTest'               # тема, первый кадр и новые окна
./gradlew e2e --tests '*VisualTest*'                      # My Travels, People и профиль в обеих темах
./gradlew e2e --tests '*FriendshipActionsTest'            # шесть действий на двух сессиях
./gradlew e2e --tests '*MyTravelsMockTest'               # UI на mock-ленте
./gradlew e2e --tests '*TabTest' --tests '*MyTravelsMockTest' -Drfr.viewportWidth=390 -Drfr.viewportHeight=844
./gradlew e2e                                             # классы параллельно, по умолчанию 4 потока (-Drfr.threads)
./gradlew e2e --tests '*PhotoDeletionTest'                # воспроизвести известный дефект #11
node --test rfr-e2e/failures-plugin.test.mjs              # разделение известных и новых падений
./gradlew :rfr-e2e:e2e --tests '*RegistrationTest'
./gradlew :rfr-e2e:e2e --tests '*MainPageTest'
./gradlew :rfr-e2e:allureReport                           # rfr-e2e/build/reports/allure-report/allureReport/index.html
./gradlew :rfr-e2e:allureServe                            # открыть отчёт с блоком Environment
```

Для `UserExtensionTest` нужна MySQL с миграциями `rangiffler-auth` и `rangiffler-api`. Их применяют бэкенды при запуске. Задача `test` без фильтра исключает теги `ui` и `db`. С явным `--tests` можно запустить выбранный класс любой группы.

Перед первым классом с тегом `ui` расширение `StandReadinessExtension` ждёт MySQL `:3306`, `rfr-auth :9001`, `rfr-api :8081` и фронт `:3001`. При запуске из IDE работает та же проверка. Для быстрой диагностики запусти `./gradlew e2e -Drfr.standTimeout=10`. Запуск сервисов описан в [корневом README](../README.md#запуск-стенда). В CI задача `installPlaywrightWithDeps` устанавливает Chromium и системные библиотеки Ubuntu.

Задачи `test`, `dbTest` и `e2e` выполняют тесты при каждом вызове без `--rerun-tasks`. Перед первым классом `e2e` расширение `StandSchemaExtension` сверяет обе схемы с миграциями текущей ветки через Flyway. Миграции применяют сами бэкенды.

Отчёт `allureServe` собирается из результатов `e2e` в `build/allure-results`. Задачи `test` и `dbTest` пишут в `build/allure-results-test` и `build/allure-results-dbTest`, поэтому сохраняют окружение предыдущего UI-прогона.

Задача `allureReport` очищает каталог отчёта и собирает его по [allurerc.mjs](allurerc.mjs). Категория `visual` объединяет падения с `ScreenshotMismatchError`, а `stand` — сетевые ошибки Playwright и подключения к MySQL. Следующая категория `data` выделяет ошибки SQL и ограничений БД со статусом `broken`. При совпадении нескольких правил выигрывает первое, поэтому недоступная БД остаётся в `stand`. Ошибки до запуска тестов, например при проверке миграций, попадают в глобальные ошибки.

Обычный `e2e` исключает тег `known-issue`. Для проверки [#11](https://github.com/menand/rfr/issues/11) запусти `PhotoDeletionTest` отдельно командой выше, затем собери `allureReport`. Пока мок возвращает удалённое фото, Gradle завершает этот запуск с ошибкой. Allure относит к известным проблемам только совпадение ID теста и ошибки количества карточек после перезагрузки. В `failures.md` этот случай вынесен из счётчика новых падений. Файл `build/known-issues.json` создаётся заново при сборке отчёта. После исправления удаления сними тег и удали правило.

В формах входа и регистрации `@Param(mode = MASKED)` помечает пароль и подтверждение. `SecretRedaction` заменяет их на `******` в JSON шагов теста и фикстур. Вложения Playwright, включая ZIP с сетевыми запросами, могут содержать исходные данные. Не публикуй их.

[failures-plugin.mjs](failures-plugin.mjs) создаёт рядом с `index.html` файл `failures.md`. В нём тесты со статусами `failed` и `broken` сгруппированы по категории и первой строке ошибки. Для Playwright плагин берёт текст из `message='…'`, сокращает пути до двух последних сегментов и ограничивает заголовок 120 символами. Ссылки ведут на JSON результатов, фикстур и повторных запусков. В конце перечислены глобальные ошибки. Изменение плагина запускает пересборку отчёта при следующем вызове `allureReport`.

Для разбора падений используй [rfr-failure-analysis](../.claude/skills/rfr-failure-analysis/SKILL.md). Если нужен **Playwright trace**, скачай его из Allure для основного окна или выбери **Playwright trace (session N)** для дополнительного. N — индекс параметра метода с нуля. Открой архив через `./gradlew :rfr-e2e:showTrace -Ptrace=путь/к/trace.zip`. Относительный путь отсчитывается от каталога запуска команды.

Тесты, зависящие от полного состава справочника стран, используют `@ResourceLock` с ключом `rangiffler-api.country`. Для чтения всего списка нужен `READ`, для изменения через `@TemporaryCountry` — `READ_WRITE`. Блокировка действует внутри одного запуска JUnit.

## Конфигурация

`TestConfig` читает `-Drfr.<ключ>` → `RFR_<КЛЮЧ>` → значение по умолчанию. Gradle передаёт все `-Drfr.*` в тестовую JVM.

| Ключ | По умолчанию |
|---|---|
| `rfr.frontUrl` | `http://localhost:3001` |
| `rfr.authUrl` | `http://localhost:9001` |
| `rfr.apiUrl` | `http://localhost:8081` |
| `rfr.dbUrl` | `jdbc:mysql://localhost:3306` (схема добавляется кодом) |
| `rfr.dbUser` / `rfr.dbPassword` | `root` / `secret` |
| `rfr.commit` | короткий хеш HEAD из Gradle или `unknown` |
| `rfr.standCheck` | `true` для классов с тегом `ui` |
| `rfr.standTimeout` | 180 секунд, в CI 300 |
| `rfr.migrationCheck` | `true` для `e2e`, иначе `false` |
| `rfr.authMigrations` | `rfr-auth/src/main/resources/db/migration/rangiffler-auth` от корня проекта в Gradle |
| `rfr.apiMigrations` | `rfr-api/src/main/resources/db/migration/rangiffler-api` от корня проекта в Gradle |
| `rfr.browser` / `rfr.headless` | `chromium` / `true` |
| `rfr.screenshotDir` | `src/test/resources/screenshots` относительно каталога `rfr-e2e` |
| `rfr.updateScreenshots` | `false`. При `true` отсутствующий или изменившийся эталон записывается, а тест пропускается. Проверьте PNG перед коммитом. |
| `rfr.viewportWidth` / `rfr.viewportHeight` | 1920 × 1080 пикселей |
| `rfr.actionTimeout` / `rfr.navigationTimeout` | 5 и 30 секунд соответственно |

`@UiTest` объединяет тег `ui`, `@UsePlaywright(BrowserOptions.class)`, `BrowserTimeoutExtension`, `BrowserTraceExtension`, `GqlStubsExtension` и `ScreenshotDiffExtension`. Фабрика `BrowserOptions` задаёт браузер, режим запуска, размер окна, масштаб 1, светлую тему, сокращённую анимацию, локаль `en-US`, часовой пояс UTC и атрибут `data-test-id`. Расширение `BrowserTimeoutExtension` применяет таймауты к контексту Playwright перед каждым тестом.

`BrowserTraceExtension` начинает запись основного окна перед `@BeforeEach`. При падении в теле теста она завершается в `afterTestExecution`. В остальных случаях `afterEach` завершает оставшуюся запись, включая ошибки подготовки или очистки. При успехе и прерывании через JUnit Assumptions запись отбрасывается. Для вкладки Source в Trace Viewer Gradle задаёт `PLAYWRIGHT_JAVA_SRC` по умолчанию равным абсолютному пути к `rfr-e2e/src/test/java`. При прямом запуске из IDE укажи этот путь в переменной окружения конфигурации запуска.

## Архитектура

Один source set `src/test`, пакет `io.student.rangiffler`:

| Пакет | Что лежит |
|---|---|
| `config` | `TestConfig` — единственная точка чтения настроек |
| `api` | `GraphQlClient` отправляет запросы в `rfr-api` через Retrofit, `GqlResponse` показывает HTTP-статус, заголовок `WWW-Authenticate`, данные и тип первой ошибки GraphQL. Без JUnit, SQL, локаторов и `ui`. |
| `auth` | `TokenClaims` читает payload JWT без проверки подписи. Вход в `rfr-auth` без браузера: Authorization Code + PKCE через Retrofit и OkHttp, переходы вручную (`followRedirects(false)`); `OAuthClient` — допускает параллельные вызовы, `login(username, password)` проходит `/oauth2/authorize` → `/login` → `/oauth2/authorize?continue` → `/oauth2/token` и возвращает `Tokens`; cookies принадлежат входу, а не клиенту: каждый `login` создаёт свой `JavaNetCookieJar` и передаёт его в request tag, а network interceptor `TaggedCookies` подставляет и сохраняет cookies тега, поэтому параллельные входы не делят `JSESSIONID`; `CsrfToken` — скрытое поле `_csrf` страницы входа (CSRF хранится в сессии, cookie `XSRF-TOKEN` нет); `Reply` — ответ шага с проверкой статуса и `Location`; `Pkce` — verifier и challenge S256; `Tokens` — access и id token из ответа `/oauth2/token`; без JUnit, SQL, локаторов и Playwright |
| `stand` | `Stand` повторяет TCP- и HTTP-проверки только для ещё недоступных сервисов. |
| `jupiter` | `UserExtension` обрабатывает `@User`, а `UsersQueueExtension` — `@StaticUser`. `SessionExtension` создаёт контекст для каждого `@Session`. `ThemeExtension` применяет `@Theme` до первой загрузки в основном контексте и в сессиях. Тема метода имеет приоритет над темой класса, включая внешний класс. `GqlStubsExtension` разрешает один параметр `GqlStubs` для основного контекста и регистрирует его в Store. `ScreenshotDiffExtension` прикладывает к Allure каждое расхождение скриншотов, включая ошибки внутри `assertAll`, их причины и подавленные исключения. Мишени `@ProbeTarget` запускает только EngineTestKit. Gradle исключает тег `probe-target` из всех трёх задач. Для намеренно падающих мишеней trace не пишется. |
| `data` | `TestUser`, `UserRequest`, `TearDown` и ожидаемые данные ленты `MockPhoto` |
| `data/fixture` | `UserRequest.fixture()` оборачивает `SingleUserFixture` в `UserWithRelationsFixture` для каждого запрошенного типа связи из `Relation`. При ограниченных правах `UserWithAuthoritiesFixture` удаляет лишние права основного пользователя до создания связей. `UserExtension` оборачивает корень в `AllureUserFixture`, который показывает создание и удаление пользователя вместе с SQL всего дерева в секциях подготовки и очистки теста. JUnit Store хранит и закрывает корневую фикстуру. |
| `session` | `GuestSession` и `UserSession`. При `@Session(useStubs = true)` метод `stubs()` возвращает `Optional` со стабами дополнительного контекста. Store хранит `AllureSessionFixture` до начала входа. В Set up видны открытие гостевой страницы или вход пользователя, в Tear down — закрытие сессии. Вложенная фикстура снимает стабы и закрывает контекст через `TearDown`. |
| `data/db` | Объекты `AuthAccount`, `AuthorityGrant`, `ApiProfile`, `Friendship` и `Friendships` работают с SQL через `Jdbc` и `Databases`. `P6DataSource` оборачивает пул Hikari. После подстановки параметров через `DefaultEventListener` слушатель `AllureSql` записывает запрос шагом теста или фикстуры, при ошибке добавляет статус `FAILED` и стек вызовов. `spy.properties` отключает запись `spy.log`. `Migrations` вызывает валидацию Flyway. |
| `report` | `SecretRedaction` подключён через ServiceLoader к жизненному циклу тестов и контейнеров Allure. Перед записью JSON он заменяет значения параметров с режимом `HIDDEN` или `MASKED` на `******` в названиях, параметрах, сообщениях и стеках ошибок соответствующего теста или фикстуры, включая вложенные шаги. Вложения сохраняются отдельно и не обрабатываются. |
| `utils` | `RandomDataUtils` генерирует случайные имена пользователей и пароли |
| `visual` | `BaselineStore` хранит PNG в `<rfr.screenshotDir>/<ОС>/<браузер>/`. `ScreenshotAssertions` сравнивает изображения через `image-comparison` с допуском 0,03% различающихся пикселей по умолчанию. При несовпадении `ScreenshotMismatchError` передаёт эталон, текущий снимок и разницу в `ScreenshotDiff`. Если эталона нет или он обновлён, `MissingBaselineException` или `BaselineWrittenException` прерывает тест. |
| `domain` | `Notification` задаёт тексты уведомлений, `PeopleAction` — кнопки строки People, `FriendStatus` — набор кнопок и наличие плашки `Waiting...`. |
| `network` | `GqlRequest` разбирает запросы GraphQL через Jackson 3. `AwaitedGqlOperation` ждёт ответ по имени операции. `GqlStubs.add` регистрирует обработчик `GqlOperation` в одном контексте, `close()` снимает его. `hold` удерживает запросы до `HeldOperation.release()`. `StubbedOperation` подменяет ответ файлом из ресурсов через `shouldReturnBody` или возвращает ошибку `GqlErrorType` через `error`. `shouldPatchBody` регистрирует `PatchedOperation`, который меняет значения настоящего ответа по JSON Path, сохраняя статус и заголовки. При ошибке или отсутствии совпадений обработчик отменяет запрос и сообщает имя операции и путь. Если путь не нашёл значений, причина ошибки содержит HTTP-статус ответа. Остальные операции проходят через `fallback()`. |
| `ui` | `page` — Page Objects, `component` — общие части страниц, включая `Snackbar` |
| `test` | сценарии по функциям в `auth`, `profile`, `people`, `travels` и примеры регистрации `@ExtendWith` в `demo` |

Реализации `SuiteExtension` подключаются через ServiceLoader в `src/test/resources/META-INF/services/org.junit.jupiter.api.extension.Extension`. Автообнаружение включено в `junit-platform.properties`. Корневой Store JUnit хранит один `SuiteRun` на каждую реализацию и вызывает `afterSuite` при закрытии.

JUnit вызывает `beforeAll` в порядке регистрации. Первым идёт `AllureEnvironmentExtension`, чтобы даже при сбое следующей проверки записать `environment.properties` в `allure.results.directory`. Расширение читает версии схем через Flyway только в прогонах с классами `ui`. Без таких классов или при недоступной БД обе версии получают значение `unavailable`. Затем `StandReadinessExtension` ждёт сервисы, и только после этого `StandSchemaExtension` сверяет миграции с MySQL.

Расширения в `jupiter` связывают JUnit и Playwright с остальными пакетами без SQL, сетевых запросов и локаторов. В `data` нет JUnit, в `test` нет локаторов и SQL. Состояние теста хранится в Store расширения. Из пакетов проекта `network` зависит только от `config`. Стабы и ожидания запросов используются в тестах и сессиях, в `ui` их нет.

Для `@User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1)` тест получает друга, отправителя входящей заявки и получателя исходящей. Каждый доступен в соответствующем списке `TestUser`.

Для второго окна используй `@Session GuestSession guest` или `@Session @User UserSession bob`. В `beforeEach` расширение `UserExtension` создаёт пользователя для каждого `@User`. В `beforeTestExecution` расширение `SessionExtension` получает его через `UserExtension.user(context, parameterIndex)` и регистрирует отдельную фикстуру контекста в Store до входа через UI. У гостя доступна `landingPage()`, у пользователя — `user()` и `mainPage()`. Для каждой сессии `SessionExtension` начинает запись до входа и завершает её в `afterTestExecution`. При ошибке только в `@AfterEach` останется основной trace, поскольку записи сессий к этому моменту уже отброшены.

В [FriendshipActionsTest](src/test/java/io/student/rangiffler/test/people/FriendshipActionsTest.java) один участник выполняет действие и ждёт уведомление. Второй впервые открывает People после действия и проверяет результат. Это гарантирует свежий запрос без перезагрузки. Условия и дополнительные задачи описаны в [ДЗ 06](../docs/lessons/06/homework/README.md).

Для сценариев без создания данных `@StaticUser` берёт одного из трёх пользователей общей очереди на срок теста. В учебном пуле пары сгенерированы в памяти и не зарегистрированы на стенде. Если за две секунды никто не освободился, тест завершается с ошибкой.

## Агент

Для Page Objects используй `rfr-page-objects`, для подготовки данных — `rfr-test-data`, для проверки владения ресурсами — `rfr-test-review`. В Codex и Claude Code ревью можно поручить субагенту `test-reviewer`. Проверяй роли и доступные имена через Playwright MCP и подтверждай результат запуском теста в Gradle.
