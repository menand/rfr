# rfr-e2e

- Для страниц и компонентов используй [rfr-page-objects](../.claude/skills/rfr-page-objects/SKILL.md). Тесты, фикстуры и расширения держи в пакетах по [README](README.md#архитектура).
- Вход в тестах выполняй через UI. Токены в localStorage не подставляй.
- Создавай и удаляй данные через `@User` → `UserExtension` → `UserFixture`. Избегай широких `DELETE` и `TRUNCATE`.
- Без комментариев и Javadoc в Java, Gradle, SQL и properties. Смысл передают имена и `@Step`.
- Подтверждай сценарий прогоном Gradle. Для одного UI-класса используй `./gradlew :rfr-e2e:e2e --tests '*ИмяТеста'`.
