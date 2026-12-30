# rfr-e2e

- Для страниц и компонентов используй [rfr-page-objects](../.claude/skills/rfr-page-objects/SKILL.md). Тесты, фикстуры и расширения держи в пакетах по [README](README.md#архитектура).
- Вход в тестах выполняй через UI. Токены в localStorage не подставляй.
- Создавай и удаляй данные через `@User` → `UserExtension` → `UserRequest.fixture()`. Избегай широких `DELETE` и `TRUNCATE`. Для ревью владения ресурсами используй [rfr-test-review](../.claude/skills/rfr-test-review/SKILL.md) и `test-reviewer`.
- Без комментариев и Javadoc в Java, Gradle, SQL и properties. Смысл передают имена и `@Step`.
- Помечай браузерные классы `@UiTest`. Аннотация задаёт тег `ui`, настройки Playwright и таймауты. Подтверждай сценарий прогоном Gradle. Для одного UI-класса используй `./gradlew :rfr-e2e:e2e --tests '*ИмяТеста'`.
- Второй пользователь в браузере — параметр `@Session @User UserSession` (или `@Session GuestSession` для гостя): `SessionExtension` открывает отдельный `BrowserContext`, входит через UI и закрывает контекст после теста; пользователя создаёт `UserExtension`. Контексты в тестах не создаются.
- Тексты уведомлений и подписи, которые тест передаёт в Page Object, — значения `enum` (`Notification`, `PeopleTab`, `PeopleAction`), а не строковые литералы; уведомления проверяет `Snackbar`.
