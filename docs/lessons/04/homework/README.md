# Домашнее задание к занятию 04. JUnit 6 — регистрация extension'ов и suite

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Публичный API классов задан заранее, придумывать его не нужно. Объем — около 4,5 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Код занятия

Начать ДЗ можно одним из двух способов.

**Из бандла.** Бандлы предыдущих занятий уже применены. Подтяните код занятия из бандла `rfr-l04.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

```bash
git fetch ./rfr-l04.bundle v3/l04-junit-live:v3/l04-junit-live
git switch -c hw/04-junit-suite v3/l04-junit-live
```

**Вручную, без бандла.** Повторите за преподавателем все, что было написано на занятии, в своей ветке от результата предыдущего ДЗ. Перед началом задач ваш проект должен совпадать с состоянием на конец занятия: те же классы, настройки и зеленые тесты. Если что-то не сходится, сверьтесь с бандлом или записью занятия, иначе задачи могут не лечь на ваш код.

## Базовая часть

На занятии появились `SuiteExtension` (один вызов `beforeSuite`/`afterSuite` на прогон через root Store) и первая реализация — `StandSchemaExtension`, подключенная через `META-INF/services`. В ДЗ вы пишете еще две реализации того же интерфейса и пробы к ним.

### Б1. `AllureEnvironmentExtension` — окружение прогона в отчете (1 ч)

**Образец с занятия:** `StandSchemaExtension` — реализация `SuiteExtension`, работает в `beforeSuite`, подключена через ServiceLoader.

**Что сделать.** Вторая реализация, которая работает в `afterSuite`: пишет файл `environment.properties` в каталог результатов Allure. Allure показывает его блоком Environment на главной странице отчета.

```java
public final class AllureEnvironmentExtension implements SuiteExtension {
  @Override
  public void afterSuite(ExtensionContext context);
}

// TestConfig
public static String commit();   // ключ rfr.commit, по умолчанию "unknown"
```

- Каталог — параметр конфигурации `allure.results.directory` (`context.getConfigurationParameter`), по умолчанию `build/allure-results`: Gradle запускает тесты из папки модуля.
- Ключи файла: `frontUrl`, `authUrl`, `apiUrl`, `browser`, `headless`, `commit` и версия миграций каждой схемы из Flyway: ключ — имя схемы, значение — `Migrations.version()`, схемы обходите через `Databases.values()`.
- Если MySQL недоступна, версия схемы — `unavailable`, а файл все равно пишется.
- Хеш коммита передает Gradle, тест сам не запускает `git`:

  ```groovy
  // rfr-e2e/build.gradle, tasks.withType(Test)
  systemProperty 'rfr.commit', providers.exec {
      commandLine 'git', 'rev-parse', '--short', 'HEAD'
      ignoreExitValue = true
  }.standardOutput.asText.get().trim()
  ```

- В `META-INF/services/org.junit.jupiter.api.extension.Extension` запись идет **первой**, перед `StandSchemaExtension`. JUnit вызывает `beforeAll` extension'ов по порядку регистрации; если `beforeSuite` другой реализации упадет, `beforeAll` следующих уже не вызовется. Стоя первой, `AllureEnvironmentExtension` успевает зарегистрировать свой `SuiteRun`, и `afterSuite` выполнится при любом исходе.

Проба `jupiter/probe/AllureEnvironmentExtensionTest` по образцу `SuiteExtensionTest`: мишень — класс с одним пустым тестом; тест `environmentHasAllKeys(@TempDir Path dir)` запускает ее через EngineTestKit с `allure.results.directory` во временном каталоге и проверяет, что в файле есть все ключи.

**Готово, когда:** после `./gradlew e2e` и `./gradlew :rfr-e2e:allureServe` в отчете виден блок Environment.

### Б2. `StandReadinessExtension` — ждем стенд вместо падения (2 ч)

**Образец с занятия:** `StandSchemaExtension`, а в ДЗ 02 — скрипт `scripts/wait-for-stand.sh`.

Сейчас стенд ждет задача Gradle `waitForStand`. Поэтому UI-тест, запущенный из IDE при выключенном фронте, падает таймаутом Playwright с непонятной ошибкой. Перенесите ожидание в JUnit: третья реализация `SuiteExtension` опрашивает сервисы до первого UI-класса.

**Что сделать.** Пакет `stand` с объектами сервисов и стенда и сам extension:

```java
package io.student.rangiffler.stand;

public interface Service {
  String name();          // "rfr-auth"
  String hint();          // команда, которая поднимает сервис: "./gradlew runAll"
  boolean responds();     // один запрос с таймаутом, без ожидания
}

public final class TcpService implements Service {
  public TcpService(String name, String hint, URI address);     // MySQL: открывается TCP-соединение
}

public final class HttpService implements Service {
  public HttpService(String name, String hint, URI uri);         // ответ 2xx на GET
  public HttpService(String name, String hint, HttpRequest request, IntPredicate accepted);
}

public final class Stand {
  public Stand(List<Service> services, Duration timeout, Duration pause);
  public void await();    // опрашивает молчащие сервисы, пока все не ответят или не истечет timeout
}
```

```java
public final class StandReadinessExtension implements SuiteExtension {
  public StandReadinessExtension();                                   // стенд из TestConfig, тег "ui"
  public StandReadinessExtension(boolean enabled, String tag, Stand stand);
  @Override public void beforeAll(ExtensionContext context) throws Exception;  // только для классов с тегом
  @Override public void beforeSuite(ExtensionContext context);                 // stand.await(), если enabled
}

// TestConfig
public static boolean standCheck();     // rfr.standCheck, по умолчанию true
public static Duration standTimeout();  // rfr.standTimeout в секундах, по умолчанию 180
public static URI dbAddress();          // адрес MySQL для TcpService
```

Подробности:

- сервисы и признаки готовности те же, что в `wait-for-stand.sh`: MySQL — TCP, `rfr-auth` — `/.well-known/openid-configuration`, `rfr-api` — POST `{"query":"{__typename}"}` на `/graphql` (подходит любой статус), фронт — GET `frontUrl`;
- `beforeAll` вызывает `SuiteExtension.super.beforeAll(context)` только если `context.getTags()` содержит тег. Тесты без тега `ui` к стенду не обращаются;
- если таймаут истек, `await()` бросает `IllegalStateException`, в сообщении — имена молчащих сервисов и их `hint()`;
- каждый запрос ограничен таймаутом 5 с, бесконечного ожидания нет нигде;
- подсказка для `HttpService`: Vite слушает `localhost` и по IPv4, и по IPv6 не всегда, а `HttpClient` по умолчанию пробует HTTP/2. Создавайте клиент с `.version(HttpClient.Version.HTTP_1_1)` и проверяйте все адреса `InetAddress.getAllByName(host)`;
- порядок в `META-INF/services`: `AllureEnvironmentExtension`, `StandReadinessExtension`, `StandSchemaExtension`. Сверке миграций нужна MySQL, поэтому ожидание идет раньше;
- задача `e2e` больше не зависит от `waitForStand`; в job `e2e` в CI задайте `RFR_STAND_TIMEOUT: 300`.

Главное: `beforeAll` вызывается на каждый класс, а стенд ждут один раз за прогон и только для UI-классов.

```mermaid
sequenceDiagram
  participant J as JUnit
  participant R as StandReadinessExtension
  participant St as Stand
  J->>R: beforeAll(первый класс с тегом ui)
  R->>St: await()
  J->>R: beforeAll(второй класс с тегом ui)
  Note over R: стенд уже дождались — пропуск
  J->>R: beforeAll(класс без тега)
  Note over R: тега нет — пропуск
```

**Готово, когда:** `./gradlew e2e` с остановленным фронтом ждет; если в это время запустить `npm run dev`, прогон проходит; с `-Drfr.standTimeout=10` и без фронта падает с ошибкой, в которой есть `rfr-gql-client` и `npm run dev`.

### Б3. Пробы `StandReadinessExtensionTest` (1,5 ч)

**Образец с занятия:** `SuiteExtensionTest` — мишени `@ProbeTarget`, запуск через EngineTestKit, проверка событий.

**Что сделать.** Пробы запускают настоящий `StandReadinessExtension` против подставного HTTP-сервера на эфемерном порту. Готовые части:

```java
// подставной сервис: отвечает 200, когда ready.getAsBoolean(), иначе 503, и считает запросы
HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
server.createContext("/", exchange -> {
  requests.incrementAndGet();
  exchange.sendResponseHeaders(ready.getAsBoolean() ? 200 : 503, -1);
  exchange.close();
});
server.start();
```

Мишени получают extension через `@ExtendWith(StubbedStand.class)`, где `StubbedStand implements BeforeAllCallback` создает `new StandReadinessExtension(check, "probe-stand", new Stand(List.of(new HttpService("rfr-stub-7319", "start the stub", uri)), timeout, Duration.ofMillis(100)))` и вызывает его `beforeAll`. Порт, флаг и таймаут передаются в мишень через `configurationParameter` EngineTestKit. Две мишени: `Guarded` с `@Tag("probe-stand")` и `Untagged` без тега.

```mermaid
flowchart LR
  P[Проба] -->|запускает| K[EngineTestKit] --> M[Мишень] --> S[StubbedStand] -->|создает| R[StandReadinessExtension] -->|опрашивает| H[HttpServer пробы]
```

| Проба | Сервис | Ожидание |
|---|---|---|
| `testsRunWhenServiceRespondsLater` | начинает отвечать через 2 с, таймаут 10 с | тест мишени выполнен |
| `testsDontRunWhenServiceStaysSilent` | всегда 503, таймаут 700 мс | тест мишени не стартовал |
| `failureNamesSilentService` | всегда 503 | в ошибке контейнера есть `rfr-stub-7319` |
| `disabledCheckSendsNoRequests` | проверка выключена | 0 запросов |
| `untaggedClassSendsNoRequests` | мишень `Untagged` | 0 запросов |

**Готово, когда:** пробы зеленые. Красная проверка: уберите повтор опроса в `Stand.await()` — `testsRunWhenServiceRespondsLater` падает. Откатите через `git revert`.

## AI в базовой части

Б2 и Б3 сделайте с агентом. Дайте ему этот раздел ДЗ целиком и попросите сначала показать план и сигнатуры, код — после вашего ОК. Затем ревью subagent'ом `test-reviewer`: правило 13 skill `rfr-test-review` (реализации `SuiteExtension` — только через ServiceLoader) должно распознать регистрацию `StandReadinessExtension` через `@ExtendWith`. Сделайте временную правку с `@ExtendWith(StandReadinessExtension.class)` на одном тесте, приложите замечание агента к PR и откатите правку.

## Задачи со звездочкой

1. **⭐ `@BeforeSuite` вместо `SuiteExtension`.** Перенесите сверку миграций в `@BeforeSuite` класса `@Suite` из `junit-platform-suite` и уберите `StandSchemaExtension` из `META-INF/services`. Проверьте и запишите: сколько раз выполняются тесты в `./gradlew e2e`, если не ограничивать движки; выполняется ли `@BeforeSuite` при запуске одного класса из IDE и при `--tests '*TabTest'`; как падение `@BeforeSuite` выглядит в Gradle и в Allure. Попытка — отдельным коммитом, затем `git revert`.
2. **⭐ `LauncherSessionListener`.** Та же сверка в `launcherSessionOpened`, регистрация в `META-INF/services/org.junit.platform.launcher.LauncherSessionListener` (понадобится `junit-platform-launcher` в `testImplementation`). Проверьте: срабатывает ли слушатель в `:rfr-e2e:test`, сколько раз при `maxParallelForks = 2`, внутри `EngineTestKit`, как Gradle и IDE показывают исключение. Попытка — коммитом и `git revert`. В PR — таблица «`SuiteExtension` / `@BeforeSuite` / `LauncherSessionListener`»: когда срабатывает, видит ли запуск из IDE, знает ли о `Store` и тегах, как падает.
3. **⭐ Порядок в `META-INF/services` на практике.** Поставьте `AllureEnvironmentExtension` после `StandSchemaExtension`, сломайте схему и убедитесь, что `environment.properties` не появился; верните порядок и проверьте, что файл появляется и при сломанной схеме, и при остановленной MySQL.

## Как сдать

PR в ваш форк. В описании: скриншот блока Environment, вывод красной проверки из Б3, замечание `test-reviewer` по правилу 13, что сделал агент и что вы руками.

Проверяем: `./gradlew :rfr-e2e:test` ×2 и `./gradlew e2e` ×2 на поднятом стенде; `:rfr-e2e:test` не обращается к стенду; `e2e` не зависит от `waitForStand`; ни одна из трех реализаций `SuiteExtension` не подключена через `@ExtendWith`.
