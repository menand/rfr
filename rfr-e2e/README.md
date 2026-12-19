# rfr-e2e

E2E-тесты Rangiffler: JUnit 6.1.3, Playwright Java 1.63 (`@UsePlaywright`), Allure 3, `JdbcClient` для фикстур.

## Запуск

```bash
./gradlew :rfr-e2e:installPlaywright                      # один раз: браузер Chromium
./gradlew :rfr-e2e:test                                   # тесты без тега ui
./gradlew :rfr-e2e:test --tests '*UserExtensionTest'      # проверки JUnit без браузера
./gradlew e2e
./gradlew :rfr-e2e:e2e --tests '*RegistrationTest'
./gradlew :rfr-e2e:e2e --tests '*MainPageTest'
./gradlew :rfr-e2e:allureReport                           # rfr-e2e/build/reports/allure-report/allureReport/index.html
```

Для `UserExtensionTest` нужна MySQL с миграциями `rangiffler-auth` и `rangiffler-api`. Их применяют бэкенды при запуске. Задача `test` без фильтра исключает `ui`. С явным `--tests` она может запустить и выбранный UI-тест из IDE, если стенд уже работает.

Задача `e2e` ждёт MySQL `:3306`, `rfr-auth :9001`, `rfr-api :8081` и фронт `:3001`. Настройка ожидания и запуск сервисов описаны в [корневом README](../README.md#запуск-стенда). В CI задача `installPlaywrightWithDeps` устанавливает Chromium и системные библиотеки Ubuntu.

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

## Архитектура

Один source set `src/test`, пакет `io.student.rangiffler`:

| Пакет | Что лежит |
|---|---|
| `config` | `TestConfig` — единственная точка чтения настроек |
| `jupiter` | `UserExtension` обрабатывает `@User`. `ProbeTargetCondition` разрешает запуск мишеней `@ProbeTarget` только внутри EngineTestKit в `UserExtensionTest`. |
| `data` | `UserRequest.fixture()` оборачивает `SingleUserFixture` декораторами `UserWithFriendsFixture` и `UserWithIncomeInvitationsFixture`. JUnit Store хранит и закрывает корневую фикстуру. |
| `data/db` | Объекты `AuthAccount`, `ApiProfile`, `Friendship` и `Friendships` работают с SQL через `Jdbc` и `Databases`. |
| `utils` | `RandomDataUtils` генерирует случайные имена пользователей и пароли |
| `ui` | `page` — Page Objects, `component` — общие части страниц |
| `test` | сценарии по функциям: `auth`, `profile`, `people` |

Правила: в `jupiter` нет SQL и локаторов; в `data` нет JUnit; в `test` нет локаторов и SQL; `ThreadLocal` для состояния теста не используется — состояние живёт в Store расширения.

## Агент

Для Page Objects используй `rfr-page-objects`, для проверки владения ресурсами — `rfr-test-review`. В Codex и Claude Code ревью можно поручить субагенту `test-reviewer`. Проверяй роли и доступные имена через Playwright MCP и подтверждай результат запуском теста в Gradle.
