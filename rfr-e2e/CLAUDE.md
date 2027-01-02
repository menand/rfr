# rfr-e2e

- Для страниц и компонентов используй [rfr-page-objects](../.claude/skills/rfr-page-objects/SKILL.md). Тесты, фикстуры и расширения держи в пакетах по [README](README.md#архитектура).
- Для подготовки входа используй `@ApiLogin @User TestUser`, для API-тестов — `@ApiTest`. Форму оставляй для проверки самого входа и сценариев без параметра основного пользователя.
- Создавай и удаляй данные через `@User` → `UserExtension` → `UserRequest.fixture()`. Избегай широких `DELETE` и `TRUNCATE`. Для ревью владения ресурсами используй [rfr-test-review](../.claude/skills/rfr-test-review/SKILL.md) и `test-reviewer`.
- Без комментариев и Javadoc в Java, Gradle, SQL и properties. Смысл передают имена и `@Step`.
- Помечай браузерные классы `@UiTest`. Аннотация задаёт тег `ui`, настройки Playwright и таймауты. Подтверждай сценарий прогоном Gradle. Для одного UI-класса используй `./gradlew :rfr-e2e:e2e --tests '*ИмяТеста'`.
- Расширения в `jupiter` связывают JUnit и Playwright с `config`, `stand`, `data`, `session`, `network` и `visual`. В расширениях нет сокетов, HTTP, SQL и локаторов.
- Второй пользователь в браузере — параметр `@Session @User UserSession` (или `@Session GuestSession` для гостя): `SessionExtension` открывает отдельный `BrowserContext`, входит через API и передаёт контекст фикстуре для закрытия после теста. Пользователя создаёт `UserExtension`. Контексты в тестах не создаются.
- Единственный параметр `GqlStubs` теста управляет основным контекстом. Для дополнительного используй `@Session(useStubs = true)` и `stubs()` сессии.
- Тексты уведомлений и подписи, которые тест передаёт в Page Object, — значения `enum` (`Notification`, `PeopleTab`, `PeopleAction`), а не строковые литералы; текст ошибки от сервера передавай как `String`. Уведомления проверяет `Snackbar`.
