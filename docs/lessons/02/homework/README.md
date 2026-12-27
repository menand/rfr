# Домашнее задание к занятию 02. Окружение и агент

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Объем — около 4 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Код занятия

1. Подтяните код занятия из бандла `rfr-l02.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

   ```bash
   git fetch ./rfr-l02.bundle v3/l02-env-claude-live:v3/l02-env-claude
   git switch -c hw/02-env-agent v3/l02-env-claude
   ```

2. Если у вас остался контейнер `rfr-mysql`, запущенный через `docker run`, удалите его: `docker rm -f rfr-mysql`. Данные останутся в volume `mysql-volume`.
3. Поднимите стенд:

   ```bash
   docker compose up -d --wait                    # MySQL, ждем healthy
   ./gradlew runAll                               # rfr-auth и rfr-api параллельно
   (cd rfr-gql-client && npm ci && npm run dev)   # http://localhost:3001
   ./gradlew :rfr-e2e:installPlaywright           # браузер для тестов, один раз
   ./gradlew e2e --rerun-tasks
   ```

   Все тесты зеленые, `docker ps` показывает `rfr-mysql` со статусом `(healthy)`.

4. Откройте Claude Code в корне проекта и выполните `/memory`: агент видит корневой `CLAUDE.md`, а `CLAUDE.md` модуля подгружается, когда агент читает файлы этого модуля.

## Базовая часть

### Б1. Тег `ui` и две задачи тестов (1 ч)

**Образец с занятия:** корневая задача `e2e` и блок `tasks.withType(Test)` в Gradle.

Сейчас `e2e` просто вызывает `:rfr-e2e:test`, а он запускает все тесты подряд. Со следующего занятия появятся тесты без браузера, и им не нужен поднятый стенд. Разделите тесты тегом.

**Что сделать.**

1. Пометьте `@Tag("ui")` все классы с браузером: `RegistrationTest`, `MainPageTest`, `ProfileTest`, `LoginNegativeTest`.
2. В `rfr-e2e/build.gradle`:

   ```groovy
   tasks.withType(Test).configureEach {
       // то, что уже есть, плюс:
       outputs.upToDateWhen { false }    // тесты запускаются при каждом вызове, без --rerun-tasks
   }

   test {
       failOnNoDiscoveredTests = false   // без UI-тестов в модуле пока нет ни одного теста
       useJUnitPlatform {
           excludeTags 'ui'
       }
   }

   tasks.register('e2e', Test) {
       group = 'verification'
       description = 'Runs UI tests against a running stand'
       testClassesDirs = sourceSets.test.output.classesDirs
       classpath = sourceSets.test.runtimeClasspath
       useJUnitPlatform {
           includeTags 'ui'
       }
   }
   ```

3. В корневом `build.gradle` уберите задачу `e2e`: Gradle сам найдет `:rfr-e2e:e2e` по имени `./gradlew e2e`.
4. Уберите `--rerun-tasks` из корневого `CLAUDE.md` и README.

**Готово, когда:** `./gradlew :rfr-e2e:test` проходит без стенда и без браузера, `./gradlew e2e` два раза подряд запускает UI-тесты (а не пишет `UP-TO-DATE`).

### Б2. Запреты и хук на соседних объектах (1 ч)

**Образец с занятия:** `deny` для `git push *` и `rm *` в `.claude/settings.json`; ветка `tsc` в `.claude/hooks/compile.sh`.

**Что сделать.**

1. Правило `rm *` не ловит другие способы удалить файл, правило `git push *` — другие формы push. Добавьте в `deny`:

   ```
   Bash(git -C * push *)    Bash(git -c * push *)   Bash(git rm *)       Bash(git clean *)
   Bash(/bin/rm *)          Bash(command rm *)      Bash(rmdir *)        Bash(unlink *)
   Bash(find * -delete*)    Bash(find * -exec rm *) Bash(xargs rm *)
   ```

   Проверьте: агент получает отказ на `unlink` и `git -C . push`, а `mv файл .файл.<время>.bak` по-прежнему разрешен.

2. Хук компилирует фронт через `tsc`, а CI еще гоняет ESLint. Добавьте ESLint в ту же ветку `case` для `rfr-gql-client/src/*.ts|*.tsx`. ESLint с flat config запускается из папки `rfr-gql-client`, а путь к файлу передается относительно нее:

   ```bash
   cmd=(bash -c 'cd rfr-gql-client && npx tsc --noEmit -p . && npx eslint --max-warnings 0 "$1"' _ "${rel#rfr-gql-client/}")
   ```

3. Сделайте заведомо некорректную правку в Java и в TSX и убедитесь, что агент получил ошибку из хука и сам ее исправил.

**Готово, когда:** в PR есть оба фрагмента вывода хука и отказ агента на одну из новых команд.

### Б3. Ожидание стенда (40 мин)

**Образец с занятия:** healthcheck MySQL в `compose.yaml` и `docker compose up --wait`: команда ждет готовности сервиса, а не просто запуска контейнера.

Сделайте то же для всего стенда: перед UI-тестами Gradle ждет, пока ответят MySQL, `rfr-auth`, `rfr-api` и фронт.

**Что сделать.**

1. Скрипт `scripts/wait-for-stand.sh`:
   - общий дедлайн из переменной `WAIT_TIMEOUT`, по умолчанию 180 с;
   - сервисы опрашиваются по очереди раз в 2 с, каждый запрос ограничен 5 с;
   - признаки готовности:

     | Сервис | Признак |
     |---|---|
     | MySQL | открывается TCP-порт: `bash -c 'exec 3<>/dev/tcp/127.0.0.1/3306'` |
     | `rfr-auth` | `curl -fsS -m 5 http://localhost:9001/.well-known/openid-configuration` |
     | `rfr-api` | `curl -sS -m 5 -X POST -H 'Content-Type: application/json' -d '{"query":"{__typename}"}' http://localhost:8081/graphql` |
     | `rfr-gql-client` | `curl -fsS -m 5 http://localhost:3001` |

   - когда сервис готов, скрипт пишет `<сервис> готов`; если дедлайн истек — `<сервис> не поднялся за N с` в stderr и `exit 1`.
2. Задача в `rfr-e2e/build.gradle`, и `e2e` от нее зависит:

   ```groovy
   def waitForStand = tasks.register('waitForStand', Exec) {
       group = 'verification'
       description = 'Waits until MySQL, rfr-auth, rfr-api and the front respond'
       workingDir = rootProject.projectDir
       commandLine 'scripts/wait-for-stand.sh'
   }
   // в задаче e2e:
   dependsOn waitForStand
   ```

**Готово, когда:** при остановленном фронте `./gradlew e2e` ждет; если в это время запустить `npm run dev`, прогон проходит; а с `WAIT_TIMEOUT=10` и без фронта падает с `rfr-gql-client не поднялся за 10 с`.

### Б4. Job `e2e` в CI с агентом (1,5 ч)

**Образец с занятия:** jobs `changes`, `backend` и `frontend` в `.github/workflows/ci.yml`, которые агент писал в plan mode по промпту «цель + критерии».

**Что сделать.** Тем же способом поставьте агенту задачу на job `e2e`, который поднимает стенд и прогоняет UI-тесты на пулл-реквесте.

1. Сначала добавьте в `rfr-e2e/build.gradle` задачу, которая ставит браузер вместе с системными библиотеками Ubuntu. Задача `installPlaywright` ставит только браузер:

   ```groovy
   tasks.register('installPlaywrightWithDeps', JavaExec) {
       classpath = sourceSets.test.runtimeClasspath
       mainClass = 'com.microsoft.playwright.CLI'
       args 'install', '--with-deps', 'chromium'
   }
   ```

2. Включите plan mode и дайте агенту промпт:

   > Цель: в `.github/workflows/ci.yml` нужен job `e2e`, который на пулл-реквесте поднимает стенд rfr и прогоняет `./gradlew e2e`.
   >
   > Критерии:
   > - job запускается, только если менялись `rfr-auth`, `rfr-api`, `rfr-e2e`, `rfr-gql-client`, общие файлы Gradle или сам `ci.yml`; условие собрано из outputs job `changes`;
   > - MySQL — через `services` с образом `mysql:8.4.7`, портом 3306, паролем `secret` и healthcheck, как в `compose.yaml`;
   > - JDK 25 и Gradle — как в job `backend`, Node 22 с кешем npm — как в job `frontend`;
   > - браузер ставится задачей `:rfr-e2e:installPlaywrightWithDeps`;
   > - `./gradlew runAll` и `npm run dev` запускаются в фоне через `nohup`, их вывод пишется в файлы;
   > - ожидание стенда — задача `waitForStand` (через `e2e`), никаких `sleep`;
   > - результаты Allure (`rfr-e2e/build/allure-results`) загружаются артефактом `allure-results` с `if: always()`, логи бэкендов и фронта — артефактом при падении;
   > - у job есть `timeout-minutes`.
   >
   > Покажи план и YAML, код — после моего ОК.

3. Проверьте план по критериям, примите YAML и запустите PR.

**Готово, когда:** job `e2e` в вашем PR зеленый; в PR — ссылка на run и промпт.

## Задачи со звездочкой

1. **⭐ Документация отстала от кода.** Найдите в `README.md` (корневом и модулей) утверждения, которые больше не верны, и исправьте их. Например, `localenv.sh` больше не удаляет все Docker-контейнеры, а поднимает MySQL из `compose.yaml`, но README по-прежнему предупреждает об обратном.
2. **⭐ Короче `CLAUDE.md`.** Каждая строка `CLAUDE.md` загружается в контекст. Удалите из модульных файлов то, что агент и так узнает из кода, и оставьте только неочевидное. Проверьте результат вопросами без подсказок: «Как поднять стенд и прогнать e2e?», «Что в `rfr-api` настоящее, а что мок?», «Почему успешный snackbar на фронте не доказывает сохранение?». Если агент ошибается, правьте инструкции, а не ответ.
3. **⭐ Время job `e2e`.** Опишите в PR, сколько занимает job и что из этого времени съедает старт стенда; предложите, что можно ускорить.
4. **⭐ Другой агент.** Если вы работаете не в Claude Code, перенесите в свой агент права (`deny`) и хук компиляции и опишите, что перенести не удалось.

## Как сдать

PR в ваш форк. В описании: вывод хука из Б2, ссылка на зеленый run job `e2e` и промпт из Б4, что сделал агент и что вы руками.
