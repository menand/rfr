# Rangiffler

Учебный проект курса **QA.GURU Java Advanced (Playwright)** на основе [qa-guru/rfr](https://github.com/qa-guru/rfr).

## Модули

```
rfr/
├── rfr-auth/              # Регистрация и вход через OAuth 2.0 / OIDC
├── rfr-api/               # GraphQL API, профиль, дружба и моки ленты
├── rfr-gql-client/        # Фронтенд на React и TypeScript
└── rfr-e2e/               # UI-тесты на JUnit 6, Playwright и Allure 3
```

**Порты:**
- MySQL: 3306
- rfr-auth: 9001
- rfr-api: 8081
- rfr-gql-client: 3001

**Технологии:**
- Сборка: Java 25, Gradle 9.7.1
- Backend: Spring Boot 4.1.1, Spring for GraphQL, Spring Security, JPA, Flyway
- Frontend: React 19, TypeScript 6, Vite 8, Apollo Client 4, Material UI 9, React Router 8
- Auth: Spring Authorization Server
- БД: MySQL 8.4
- E2E: JUnit 6, Playwright Java 1.63, Allure 3


## Запуск стенда

Нужны JDK 25, Node.js 22.13+ в ветке 22.x и Docker Compose. Выполняй команды из корня проекта.

1. Запусти MySQL и дождись готовности контейнера.

```bash
bash localenv.sh
```

Скрипт выполняет `docker compose up -d mysql --wait`. Данные MySQL хранятся в томе `mysql-volume`.

2. Запусти оба бэкенда в одном терминале.

```bash
./gradlew runAll
```

3. В другом терминале запусти фронтенд.

```bash
npm --prefix rfr-gql-client ci
npm --prefix rfr-gql-client run dev
```

Открой [Rangiffler](http://localhost:3001/). Кнопка Login начинает вход через `rfr-auth`. Подробности API есть в [README модуля](rfr-api/README.md).

## Запуск тестов

- `./gradlew :rfr-e2e:test` без фильтра запускает автономные тесты без стенда.
- `./gradlew :rfr-e2e:dbTest` запускает проверки с тегом `db`, включая `UserExtensionTest`. Нужна MySQL со схемами обоих сервисов. На новой базе один раз запусти `./gradlew runAll` и дождись завершения миграций. Браузер и фронтенд для этих проверок не нужны.
- Перед первым прогоном UI-тестов установи браузер командой `./gradlew :rfr-e2e:installPlaywright`. По умолчанию используется Chromium. Для другого браузера передай один и тот же параметр, например `-Drfr.browser=webkit`, при установке и запуске тестов. На Ubuntu задача `installPlaywrightWithDeps` также устанавливает системные библиотеки.
- Перед первым UI-классом JUnit ждёт готовности MySQL, обоих бэкендов и фронта. Это работает в `./gradlew e2e` и при запуске из IDE. Общий таймаут по умолчанию составляет 180 секунд. Его можно задать переменной `RFR_STAND_TIMEOUT`. Запуск отдельных классов описан в [README модуля rfr-e2e](rfr-e2e/README.md).

## Codex

Инструкции для Codex находятся в [AGENTS.md](AGENTS.md). В [.agents/skills](.agents/skills) подключены общие с Claude Code навыки `rfr-page-objects` и `rfr-test-review`. Для отдельного ревью можно попросить Codex «Запусти субагента [test-reviewer](.codex/agents/test-reviewer.toml) и проверь изменения в rfr-e2e относительно master без правок».

В доверенном проекте открой `/hooks` в CLI или **Settings → Hooks** в приложении Codex и проверь определения в [`.codex/hooks.json`](.codex/hooks.json). Хукам нужны Python 3 и `jq`. После подтверждения `PreToolUse` проверяет команды удаления и push, а `PostToolUse` запускает проверки Java, TypeScript и ESLint после правок через `apply_patch`. Для резервной копии используй `mv файл .файл.<время>.bak`. Правила для команд вне песочницы находятся в [`.codex/rules/rfr.rules`](.codex/rules/rfr.rules).

Проверка команд охватывает явные команды задания и простые цепочки. Вызовы с подстановками, произвольные скрипты и действия через другие инструменты остаются за пределами этой проверки. Правки через shell или IDE проверяй соответствующей командой сборки.
