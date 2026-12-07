Подробности — `rfr-e2e/README.md`.

- Структура пакетов — `rfr-e2e/README.md`, раздел «Архитектура». Новые классы кладутся в существующие пакеты; класс, который не подходит под описание пакета в README, туда не кладётся — сначала спроси, куда.
- `config` — только `TestConfig`, без сети, SQL и ожиданий. Готовность и схема стенда — в `stand`.
- `jupiter` — только связка с JUnit и Playwright JUnit: расширение собирает объекты из `config`, `stand`, `data`, `session`, `network`, `visual` и вызывает их, без сокетов, HTTP, SQL и локаторов.
- В `utils` и новые пакеты-свалки (`helpers`, `common`) классы не добавляются.
- Page Objects и компоненты — по skill `rfr-page-objects` (`.claude/skills/rfr-page-objects/SKILL.md`).
- Без комментариев и Javadoc в коде `rfr-e2e` (Java, Gradle, SQL, properties): смысл передают имена и `@Step`.
- Вход в браузере через API: параметр `@ApiLogin @User TestUser` — `ApiLoginExtension` перед тестом входит этим пользователем в основной контекст, вторая сессия `@Session @User UserSession` входит так же. Оба используют `TokenLogin` из `session`: токены `OAuthClient` в localStorage фронта. Тест потом открывает нужную страницу (`new PeoplePage(page).open()`). Через UI входят только тесты самого входа и тесты, где основной контекст входит связанным пользователем (`alice.user().friends().getFirst()`). Page Objects и тесты токены в localStorage не подставляют.
- Проход сценария через Playwright MCP — не запуск теста. Успех подтверждается прогоном `./gradlew :rfr-e2e:e2e --tests '<Тест>'`.
- Тесты с браузером помечаются `@Tag("ui")`, тесты HTTP API без браузера — `@ApiTest` (тег `api`), иначе задача `e2e` их не запустит. Только API-тесты запускает `./gradlew :rfr-e2e:apiTest`.
- Тестовые данные создаются и удаляются фикстурами (`@User` → `UserExtension` → `UserFixture`), без широких `DELETE`/`TRUNCATE`.
- Второй пользователь в браузере — параметр `@Session @User UserSession` (или `@Session GuestSession` для гостя): `SessionExtension` открывает отдельный `BrowserContext`, `UserSessionFixture` входит через API (токены `OAuthClient` в localStorage фронта), контекст закрывается после теста; `@Session(useStubs = true)` даёт сессии свои `GqlStubs` в `stubs()`, а параметр `GqlStubs` теста — только стабы основного контекста, и он может быть один; пользователя создаёт `UserExtension`. Контексты в тестах не создаются.
- Тексты уведомлений и подписи, которые тест передаёт в Page Object, — значения `enum` (`Notification`, `PeopleTab`, `PeopleAction`), а не строковые литералы; уведомления проверяет `Snackbar`.
