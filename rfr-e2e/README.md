# rfr-e2e

E2E-тесты Rangiffler: JUnit 6.1.3, Playwright Java 1.63 (`@UsePlaywright`), Allure 3, `JdbcClient` для фикстур.

## Запуск

```bash
./gradlew :rfr-e2e:installPlaywright                      # один раз: браузер из `rfr.browser`, по умолчанию Chromium
./gradlew e2e                                             # все UI-тесты (тег ui)
./gradlew :rfr-e2e:e2e --tests '*MainPageTest'            # один тест
./gradlew :rfr-e2e:test                                   # всё без тега ui, стенд не нужен; с --tests тег ui не отсекается (запуск из IDE)
./gradlew :rfr-e2e:allureReport                           # rfr-e2e/build/reports/allure-report/allureReport/index.html
```

Стенд: MySQL `:3306`, `rfr-auth :9001`, `rfr-api :8081`, фронт `:3001` (см. корневой README).

Тесты, которым нужен браузер и стенд, помечены `@Tag("ui")` и запускаются задачей `e2e`. Задача `test` исключает тег `ui` и обходится без стенда. Обе задачи запускают тесты при каждом вызове, `--rerun-tasks` не нужен. Перед первым классом с тегом `ui` `StandReadinessExtension` ждёт MySQL, `rfr-auth`, `rfr-api` и фронт не дольше `rfr.standTimeout` секунд, поэтому стенд ждёт любой запуск UI-теста, в том числе из IDE; затем, только в задаче `e2e`, `StandSchemaExtension` сверяет миграции. Задача `waitForStand` (`scripts/wait-for-stand.sh`) ждёт стенд отдельно от тестов. После прогона `AllureEnvironmentExtension` пишет `environment.properties` в каталог результатов Allure.

Отчёт Allure 3 собирается по `rfr-e2e/allurerc.mjs` (`allure.report.configFile` в `build.gradle`): каталог отчёта и категории падений. `visual` — упавшие тесты, в стектрейсе которых есть `ScreenshotMismatchError`; `stand` — упавшие и сломанные тесты, в стектрейсе которых есть сетевая ошибка (`net::ERR_…` Playwright, `Connection refused`, `CommunicationsException` и `CannotGetJdbcConnectionException` MySQL). Падение класса до тестов (например, сверка миграций без базы) Allure пишет глобальной ошибкой, и в категории оно не попадает. Плагин `failures-plugin.mjs` кладёт в корень отчёта `failures.md`: упавшие и сломанные тесты по категориям из `allurerc.mjs` (кто не попал ни в одну — «Без категории»), внутри категории — по заголовку ошибки: первая строка сообщения, у ошибки Playwright — текст из `message='…'`, абсолютные пути сокращены до двух последних сегментов, длина не больше 120 символов; у каждого теста относительные ссылки на его `*-result.json`, на `*-container.json` с фикстурами (со статусом каждой) и на ретраи со статусом, в конце — глобальные ошибки со ссылками на `*-globals.json`. Задача `allureReport` очищает каталог отчёта перед генерацией (`clean = true`): иначе старые каталоги отчёта мешают Allure поднять отчёт `awesome` в корень; `failures-plugin.mjs` — вход задачи, поэтому правка плагина пересобирает отчёт. Воспроизвести: `visual` — `-Drfr.screenshotDir=<копия эталонов с подменённым PNG>`; `stand` — `-Drfr.frontUrl=http://127.0.0.1:1 -Drfr.standCheck=false` или `-Drfr.dbUrl=jdbc:mysql://127.0.0.1:1 -Drfr.standCheck=false` с задачей `test`.

## Конфигурация

`TestConfig` читает `-Drfr.<ключ>` → `RFR_<КЛЮЧ>` → значение по умолчанию. Gradle передаёт все `-Drfr.*` в тестовую JVM.

| Ключ | По умолчанию |
|---|---|
| `rfr.frontUrl` | `http://localhost:3001` |
| `rfr.authUrl` | `http://localhost:9001` |
| `rfr.apiUrl` | `http://localhost:8081` |
| `rfr.dbUrl` | `jdbc:mysql://localhost:3306` (схема добавляется кодом) |
| `rfr.dbUser` / `rfr.dbPassword` | `root` / `secret` |
| `rfr.browser` / `rfr.headless` | `chromium` / `true` |
| `rfr.screenshotDir` | `src/test/resources/screenshots` — базовые скриншоты, путь от каталога `rfr-e2e` |
| `rfr.updateScreenshots` | `false` — режим обновления эталонов: нет эталона или он не совпал — записать текущий скриншот и пропустить тест, совпал — тест проходит без записи; обновлённые эталоны проверяют в pull request |
| `rfr.standCheck` | `true` — ждать стенд перед UI-тестами |
| `rfr.migrationCheck` | `false`, задача `e2e` включает |
| `rfr.standTimeout` | `180` (секунды) |
| `rfr.commit` | `unknown`, Gradle передаёт короткий хеш `HEAD` |

## Архитектура

Один source set `src/test`, пакет `io.student.rangiffler`:

| Пакет | Что лежит |
|---|---|
| `config` | только `TestConfig` — единственная точка чтения настроек |
| `stand` | внешний стенд как объект: `Stand` ждёт, пока ответят все `Service` стенда (`TcpService`, `HttpService`); `Migrations` сверяет схему БД с миграциями бэкенда через Flyway validate и отдаёт текущую версию схемы |
| `jupiter` | всё про JUnit: `annotation` (`@User`, `@StaticUser`, `@Session`, `@ProbeTarget`, `@UiTest`, `@Theme` — светлая или тёмная тема MUI на методе или классе, аннотация метода сильнее класса, внешний класс действует на вложенные), `extension` (`UserExtension` — создаёт пользователей для всех `@User` и отдаёт их по индексу параметра; `UsersQueueExtension` — пул `@StaticUser`; `SessionExtension` — второй `BrowserContext` для `@Session`, его таймауты, тема из `@Theme` и trace упавшего теста в Allure; `ThemeExtension` — до первой загрузки страницы кладёт тему `@Theme` в localStorage `mui-mode` скриптом инициализации основного контекста и эмулирует совпадающую `colorScheme`: фронт берёт тему из `mui-mode` с `defaultMode="light"`, поэтому одна `colorScheme` контекста тему не меняет; без `@Theme` тема светлая; `@UiTest` подключает `BrowserOptions` — настройки браузера и контекста, общие для основного контекста и сессий: размер окна из `TestConfig` и для стабильных скриншотов `deviceScaleFactor` 1, светлая схема, `reducedMotion`, локаль `en-US` и часовой пояс `UTC`, `BrowserTimeoutExtension` — таймауты действий и навигации, `BrowserTraceExtension` — trace упавшего теста в Allure, `ScreenshotDiffExtension` — после теста находит все `ScreenshotMismatchError`, в том числе внутри `MultipleFailuresError` из `assertAll`, в suppressed и в причинах, и прикладывает каждую к Allure как image diff (`application/vnd.allure.image.diff`), `GqlStubsExtension` — отдаёт тесту единственный `GqlStubs` основного `BrowserContext` и держит его в Store, второй параметр `GqlStubs` — ошибка; через ServiceLoader в этом порядке: `AllureEnvironmentExtension` — после прогона пишет окружение для Allure, `StandReadinessExtension` — перед задачей `e2e` ждёт стенд, `StandSchemaExtension` — затем сверяет миграции), `condition` (`ProbeTargetCondition` — мишени probe-тестов выполняются только внутри EngineTestKit; `@ProbeTarget` ставит им тег `probe-target`, который задачи `test` и `e2e` исключают), `probe` |
| `data` | тестовые данные и их владельцы: `TestUser`, `UserRequest` собирает цепочку фикстур, `TearDown` — независимые шаги их закрытия; `fixture` — `UserFixture` с реализациями `SingleUserFixture`, `StaticUserFixture` и декораторами `UserWithFriendsFixture`, `UserWithIncomeInvitationsFixture`, `UserWithOutcomeInvitationsFixture`, `AllureUserFixture` — `UserExtension` оборачивает им корень дерева, и `create()`/`close()` становятся before- и after-фикстурами Allure «Создать пользователя …»/«Удалить пользователя …» в области теста, куда `AllureSql` пишет SQL всего дерева; `MockPhoto` — фото mock-ленты `rfr-api` с ожидаемыми страной, описанием, владельцем и числом лайков; `db` — `Databases` (пул Hikari, обёрнутый в `P6DataSource` p6spy), `Jdbc`, `AllureSql` — слушатель p6spy, `Databases` передаёт его в `P6DataSource` фабрикой слушателей после `DefaultEventListener`, который запоминает значения параметров запроса; пишет каждый выполненный запрос с подставленными значениями шагом Allure текущего теста или фикстуры, а упавший запрос — красным шагом `FAILED` с сообщением и стектрейсом ошибки; `spy.properties` оставляет только модуль `P6SpyFactory`, чтобы p6spy не писал `spy.log`; и неизменяемые объекты строк (`Row`/`Rows`: `AuthAccount`, `ApiProfile`, `Friendship`, `Friendships`), которые прячут весь SQL за `create`/`delete`/`exists` |
| `utils` | заморожен: только `RandomDataUtils` — случайные username/password; новые классы сюда не добавляются |
| `domain` | `enum` и record предметной области, которые знают тексты UI: `Notification` — уведомления, `PeopleAction` — кнопки строки People, `FriendStatus` — статус дружбы с кнопками строки и плашкой `Waiting...`; record `ServerMessage` — текст ошибки, который фронт показывает от сервера (классификации `BAD_REQUEST`, `NOT_FOUND`); без Playwright, JUnit и SQL |
| `network` | сетевой транспорт фронта для тестов: `GqlStubs` — стабы GraphQL основного `BrowserContext`: `add(GqlOperation)` регистрирует маршрут на `/graphql`, `close()` снимает зарегистрированные; `GqlOperation` — обработчик `Route` одной подменённой операции; `StubbedOperation` (`GqlStubs.shouldReturnBody(имя, ресурс)`) — полностью подменяет ответ операции JSON-файлом из `src/test/resources` (`gql/…`) или телом от `Supplier<String>`, чужие запросы отдаёт дальше через `fallback()`; `PatchedOperation` (`GqlStubs.shouldPatchBody(имя, путь, значение)`) — получает настоящий ответ операции через `route.fetch()`, заменяет значение по JSON Path (Jayway `json-path` на json-smart: провайдеры Jackson в нём только для Jackson 2) и отдаёт тело с исходными статусом и заголовками; при любом сбое подмены (путь ничего не нашёл, `fetch` или разбор тела упали) обрывает запрос и валит тест сообщением с операцией и путём, путь без совпадений называет HTTP-статус ответа; чужие запросы отдаёт дальше через `fallback()`; `GqlStubs.error(имя, GqlErrorType, текст)` — ответ операции ошибкой бэкенда: `errors[0].message` и `extensions.classification` из `GqlErrorType` (`BAD_REQUEST`, `NOT_FOUND`, `UNAUTHORIZED`, `FORBIDDEN`, `INTERNAL_ERROR`), HTTP 200, `data: null`; `HeldOperation` (`GqlStubs.hold(имя)`) — держит запросы операции, пока тест не вызовет `release()`, чужие запросы и запросы после `release()` отдаёт дальше через `fallback()`; `AwaitedGqlOperation` — выполняет действие и ждёт ответа на GraphQL-операцию с заданным `operationName`; package-private `GqlRequest` — `Request` Playwright как GraphQL-операция: `matches` по методу, адресу `/graphql` и имени операции, `operationName` и `variables` (Jackson 3), падает на запросе не к `/graphql`; используется только в тестах, не в `ui` |
| `ui` | `page` — Page Objects, `component` — общие части страниц (`Snackbar` и другие) |
| `session` | дополнительные браузерные сессии теста: `GuestSession` (гостевая страница) и `UserSession` (пользователь и `MainPage` после входа через UI), у обеих `stubs()` — `Optional<GqlStubs>` своего контекста, непустой при `@Session(useStubs = true)`; `fixture` — `SessionFixture` с реализациями `GuestSessionFixture` и `UserSessionFixture`, которые владеют своим `BrowserContext`, и декоратором `AllureSessionFixture` — `SessionExtension` оборачивает им фикстуру каждой сессии, и `create()`/`close()` становятся before- и after-фикстурами Allure «Открыть сессию …»/«Закрыть сессию …» в области теста (`guest` или username), поэтому вход второго пользователя виден в Set up, а не в теле теста |
| `visual` | инфраструктура скриншотных тестов: `BaselineStore` — базовые скриншоты одного окружения в `<rfr.screenshotDir>/<ОС>/<браузер>/<имя>.png`; `current()` берёт браузер из `TestConfig` и определяет ОС (`macos`, `windows`, `linux`), `read` отдаёт PNG или пустой `Optional`, если базового скриншота ещё нет, `write` записывает PNG и создаёт каталоги; `ScreenshotAssertions` — сравнивает PNG с базовым скриншотом из `BaselineStore` через `image-comparison` с допуском в процентах изменённых пикселей (по умолчанию 0): без эталона прерывает тест через `MissingBaselineException`, при другом размере или различии сверх допуска бросает `ScreenshotMismatchError`; при `rfr.updateScreenshots=true` вместо этого записывает текущий скриншот как эталон и прерывает тест через `BaselineWrittenException` (opentest4j `TestAbortedException`), а совпавший эталон не трогает; `ScreenshotMismatchError` (`AssertionError`) — падение скриншотного теста, несёт `ScreenshotDiff` — имя и PNG эталона, текущего скриншота и разницы; `MissingBaselineException` (opentest4j `TestAbortedException`) — прерывание теста, например без базового скриншота; сравнение изображений — библиотека `com.github.romankh3:image-comparison`; без JUnit Jupiter API, SQL и локаторов |
| `report` | отчёт Allure как предметная область: `SecretRedaction` — слушатель lifecycle Allure, зарегистрированный через ServiceLoader (`META-INF/services/io.qameta.allure.listener.TestLifecycleListener` и `…ContainerLifecycleListener`); перед записью JSON результата теста или контейнера собирает значения параметров шагов с `@Param(mode = HIDDEN)` или `MASKED` и заменяет их на `******` во всём дереве: в названиях и параметрах шагов, фикстур и теста, в сообщении и стектрейсе ошибки; вложения Allure пишет на диск сразу, поэтому слушатель их не трогает; пароли помечены `@Param(mode = MASKED)` в `CredentialsForm.fillCredentials`, `LoginPage.fillLoginForm` и `RegistrationPage.fillRegistrationForm`, поэтому в `allure-results` их нет; без JUnit, SQL и локаторов |
| `test` | только тесты по фичам (`auth`, `profile`, `people`, `travels`) и общие сценарии фичи (`PeopleLogin`, `TravelsLogin`) |

Правила содержания пакетов:

1. Пакет называется по предметной области, а не по типу класса: новых пакетов-свалок `config`, `utils`, `helpers`, `common` не заводим. Каждый класс пакета подходит под его описание в таблице выше; если класс не подходит, ему нужен другой пакет, а не исключение в таблице.
2. `config` — только `TestConfig`: читает системные свойства и переменные окружения и отдаёт значения (`String`, `URI`, `Duration`, `Path`, `boolean`). Без сети, SQL, ожиданий и объектов с поведением.
3. `stand` — что входит в стенд и как проверить его готовность и схему. Без JUnit и без SQL строк.
4. `jupiter` — только связка с JUnit и Playwright JUnit: аннотации, реализации `Extension`, `ExecutionCondition`, `OptionsFactory`, их package-private помощники (как `SuiteRun`) и probe-тесты. Расширение собирает объекты из `config`, `stand`, `data`, `session`, `network`, `visual` и вызывает их; сокетов, HTTP, SQL и локаторов в нём нет.
5. `data` — тестовые данные и их владельцы, без JUnit; `data/db` — подключения и объекты строк, весь SQL спрятан за ними.
6. `ui` — только `page` и `component` по skill `rfr-page-objects`.
7. `test` — только тесты по фичам и общие сценарии фичи (как `PeopleLogin`); без локаторов и SQL.
8. `utils` заморожен: генератор нового значения оформляется объектом в пакете своей предметной области.
9. `ThreadLocal` для состояния теста не используется — состояние живёт в Store расширения.
10. `session` — дополнительные браузерные сессии и их фикстуры, без JUnit и SQL; знает `data`, `ui`, `config`, `network`, но не `jupiter`. Контекст создаёт `SessionExtension`, закрывает фикстура из `session/fixture`; в тест уходит `GuestSession` или `UserSession`, а не фикстура.

## Агент

Page Objects пишет Claude Code по skill `rfr-page-objects`; UI исследуется через Playwright MCP (`.mcp.json`).

Доказательство корректности теста - запуск gradle таски.