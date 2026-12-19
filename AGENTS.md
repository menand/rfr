# Rangiffler в Codex

Перед правками прочитай [общие инструкции](CLAUDE.md) и инструкции нужного модуля по ссылкам в них. Команды запуска и требования к окружению есть в [README](README.md#запуск-стенда).

- Для Page Objects и компонентов используй [rfr-page-objects](.agents/skills/rfr-page-objects/SKILL.md).
- Для ревью фикстур и расширений JUnit используй [rfr-test-review](.agents/skills/rfr-test-review/SKILL.md). Если пользователь просит отдельное ревью, передай субагенту `test-reviewer` диапазон коммитов или конкретные файлы и укажи, доступна ли тестовая БД.
- Для проверки `UserExtension` запусти `./gradlew :rfr-e2e:test --tests '*UserExtensionTest'` с подготовленной MySQL. Для браузерных сценариев используй `./gradlew e2e`.
