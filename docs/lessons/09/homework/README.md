# Домашнее задание к занятию 09. Allure Report 3

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Публичный API классов задан заранее, придумывать его не нужно. Объем — около 4,5 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Код занятия

Начать ДЗ можно одним из двух способов.

**Из бандла.** Бандлы предыдущих занятий уже применены. Подтяните код занятия из бандла `rfr-l09.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

```bash
git fetch ./rfr-l09.bundle v3/l09-allure-live:v3/l09-allure-live
git switch -c hw/09-allure v3/l09-allure-live
```

**Вручную, без бандла.** Повторите за преподавателем все, что было написано на занятии, в своей ветке от результата ДЗ 08. Перед началом задач ваш проект должен совпадать с состоянием на конец занятия:

- p6spy (`p6spy:p6spy:3.9.1`) оборачивает пул Hikari в `Databases`: `P6DataSource` получает фабрику слушателей с `DefaultEventListener` (он запоминает значения параметров) и `data/db/AllureSql`; `AllureSql` пишет каждый запрос шагом `SQL: …` текущего теста или фикстуры, упавший запрос — красным шагом `FAILED`; `src/test/resources/spy.properties` оставляет только модуль `P6SpyFactory`, чтобы p6spy не писал `spy.log`;
- `data/fixture/AllureUserFixture` — декоратор корня дерева фикстур: `UserExtension` оборачивает им `UserRequest.fixture()` с областью теста `AllureJunitPlatform.scopeKey(context.getUniqueId())`, и `create()`/`close()` становятся фикстурами Allure «Создать пользователя …»/«Удалить пользователя …» с SQL всего дерева внутри; в `build.gradle` явно подключен `allure-junit-platform`;
- пакет `report`: `SecretRedaction` — слушатель lifecycle Allure (ServiceLoader, `META-INF/services/io.qameta.allure.listener.TestLifecycleListener` и `…ContainerLifecycleListener`), который перед записью JSON заменяет на `******` значения параметров шагов с `@Param(mode = HIDDEN)` или `MASKED` во всем дереве результата;
- `rfr-e2e/allurerc.mjs` подключен через `allure { report { configFile = file('allurerc.mjs') } }`: каталог отчета, плагин `awesome`, категории `visual` (`ScreenshotMismatchError` в стектрейсе) и `stand` (сетевые ошибки Playwright и MySQL в стектрейсе);
- плагин `rfr-e2e/failures-plugin.mjs` кладет в корень отчета `failures.md`: падения по категориям и заголовку ошибки, у каждого теста ссылки на его `*-result.json`, на `*-container.json` с фикстурами и на ретраи, в конце глобальные ошибки; задача `allureReport` очищает каталог отчета (`clean = true`) и объявляет плагин своим входом;
- `./gradlew e2e` зеленый, `./gradlew :rfr-e2e:allureReport` кладет `failures.md` в `rfr-e2e/build/reports/allure-report/allureReport`.

Если что-то не сходится, сверьтесь с бандлом или записью занятия, иначе задачи могут не лечь на ваш код.

## Базовая часть

### Б1. Вход сессии — фикстура Allure (1,5 ч)

**Образец с занятия:** `AllureUserFixture` — декоратор `UserFixture`, который превращает `create()` и `close()` в фикстуры Allure «Создать пользователя …» и «Удалить пользователя …» в области теста.

Сейчас вход второго пользователя через `@Session` (`UserSessionFixture.create()` — вход через UI) попадает в тело теста, хотя по смыслу это подготовка. Повторите декоратор для фикстур сессий.

**Что сделать.**

```java
package io.student.rangiffler.session.fixture;

public final class AllureSessionFixture<T> implements SessionFixture<T> {
  public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope);
  public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope, AllureLifecycle lifecycle);
  @Override public T session();     // делегирует в origin
  @Override public void create();   // фикстура "Открыть сессию <name>" через lifecycle.startBeforeFixture
  @Override public void close();    // фикстура "Закрыть сессию <name>" через lifecycle.startAfterFixture
}
```

- Устройство — как у `AllureUserFixture`: случайный `AllureExternalKey` на фикстуру, статус `PASSED` при успехе, статус и детали ошибки при падении, `stopFixture` в `finally`. Первый конструктор берет `Allure.getLifecycle()` и делегирует во второй.
- `name` для гостя — `guest`, для пользователя — его `username`.
- `SessionExtension` оборачивает созданную фикстуру: `new AllureSessionFixture<>(fixture, name, AllureJunitPlatform.scopeKey(context.getUniqueId()))`, и кладет в Store уже обертку — до `create()`, как сейчас.

Образец и то, что вы пишете, — одна и та же форма:

```mermaid
flowchart LR
  UE[UserExtension] --> AU[AllureUserFixture] --> UF[UserFixture]
  SE[SessionExtension] --> AS[AllureSessionFixture] --> SF[SessionFixture]
```

**Готово, когда:** в отчете Allure у `FriendshipActionsTest` во вкладке Set up есть «Открыть сессию …» с шагами входа внутри, а в Tear down — «Закрыть сессию …»; тело теста начинается с действия актора. `SessionExtensionTest` зеленый.

### Б2. Пароли в отчете замаскированы (40 мин)

**Образец с занятия:** `SecretRedaction` заменяет на `******` значения параметров с `@Param(mode = MASKED)`. Сейчас ни один Page Object параметры не помечает, поэтому слушатель ничего не меняет, и пароли тестовых пользователей лежат в `allure-results` открытым текстом.

**Что сделать.** Пометьте пароль во всех методах, которые его принимают:

```java
// LoginPage
public LoginPage fillLoginForm(String username, @Param(mode = Parameter.Mode.MASKED) String password);
// RegistrationPage
public RegistrationPage fillRegistrationForm(String username,
    @Param(mode = Parameter.Mode.MASKED) String password,
    @Param(mode = Parameter.Mode.MASKED) String passwordConfirmation);
// CredentialsForm
public CredentialsForm fillCredentials(String username, @Param(mode = Parameter.Mode.MASKED) String password);
```

`SecretRedaction` маскирует значение и в параметре шага, и в тексте шага, поэтому `{password}` в `@Step` можно оставить.

**Готово, когда:** после `./gradlew e2e` поиск пароля тестового пользователя по `rfr-e2e/build/allure-results` ничего не находит, в том числе в `*-container.json` с фикстурой входа сессии из Б1. Красная проверка: уберите `mode` у `fillLoginForm` — пароль снова находится. Откатите через `git revert`. Строка про маскирование — в `rfr-e2e/README.md`.

### Б3. Категория `data` (40 мин)

**Образец с занятия:** категории `visual` и `stand` в `allurerc.mjs` и их разделы в `failures.md`.

**Что сделать.** Третья категория — падения из-за данных: ошибка SQL в фикстуре или нарушение ограничений БД.

```js
{
  name: "data",
  matchers: {
    statuses: ["broken"],
    trace: /BadSqlGrammarException|SQLSyntaxErrorException|DataIntegrityViolationException/,
  },
},
```

Поставьте ее после `stand`: Allure относит падение к первой подходящей категории, а недоступная MySQL — это стенд, а не данные. Объясните порядок в PR одной фразой.

**Готово, когда:** сломайте отдельным коммитом SQL в `src/test/resources/sql/api/` (например, опечатка в имени колонки в создании дружбы), прогоните тест с `@User(friends = 1)`, соберите отчет — падение попало в раздел `data` в Allure и в `failures.md`, а в фикстуре «Создать пользователя …» виден красный шаг `SQL: … FAILED`. Откатите поломку через `git revert`. Строка про категорию — в `rfr-e2e/README.md`.

### Б4. Skill разбора падений `rfr-failure-analysis` (1,5 ч, с агентом)

**Образец с занятия:** `failures.md` появился затем, чтобы агент читал только нужные JSON, а не весь `allure-results`. Skill закрепляет этот порядок работы. Он понадобится на занятиях про CI, Kafka и flaky-тесты.

**Что сделать.** Попросите агента создать `.claude/skills/rfr-failure-analysis/SKILL.md`. Промпт:

> Создай skill `.claude/skills/rfr-failure-analysis/SKILL.md` по образцу других skills в `.claude/skills`. `description`: разбор упавшего прогона rfr-e2e по отчету Allure; применять, когда просят разобрать падения, красный прогон или `failures.md`.
>
> Порядок работы:
> 1. Проверить, что отчет свежий: время изменения `failures.md` позже последнего `*-result.json` в `rfr-e2e/build/allure-results` и позже последнего коммита; если нет — сказать пересобрать отчет `./gradlew :rfr-e2e:allureReport` и остановиться.
> 2. Читать `rfr-e2e/build/reports/allure-report/allureReport/failures.md`, затем открывать только файлы по ссылкам из него: `*-result.json` упавшего теста, `*-container.json` с фикстурами, ретраи, глобальные ошибки. Не обходить `allure-results` целиком.
> 3. Для каждого падения назвать класс причины: баг продукта, ошибка теста, стенд, данные.
> 4. Для каждого падения привести доказательство: упавший шаг и сообщение; если причина в данных — SQL фикстуры из `*-container.json`; если стенд — сетевая ошибка из стектрейса.
> 5. Предложить следующее действие: issue на продукт, правка теста с указанием файла, команда поднятия стенда, правка SQL.
> 6. Одинаковые причины у нескольких тестов объединять в одну запись со списком тестов.
>
> Формат ответа — таблица «тест / класс / доказательство / действие». Не придумывай причины, которых нет в файлах; если данных не хватает, так и скажи.

Проверьте skill на настоящем красном прогоне: сломайте отдельным коммитом три теста разными способами (проверка, SQL из Б3, остановленный фронт при `-Drfr.standCheck=false`), прогоните, соберите отчет и в новой сессии спросите агента «разбери падения последнего прогона». Сверьте ответ со своим списком поломок, откатите их через `git revert`.

**Готово, когда:** skill закоммичен; в PR — список поломок, ответ агента и что совпало, а что нет.

## AI в базовой части

Изменения в `session`, `jupiter` и `report` отдайте на ревью subagent'у `test-reviewer` (`.claude/agents/test-reviewer.md`, skill `rfr-test-review`): кто владеет фикстурой Allure сессии, что будет в отчете, если вход сессии упал, может ли фикстура сессии попасть в отчет другого теста. Каждое замечание проверьте запуском или строкой кода, исправьте подтвержденные и запишите неверные.

## Задачи со звездочкой

1. **⭐ Известный баг через resolutions.** Удаление фото в `rfr-api` не работает: `Mutation.deletePhoto` — мок, он отвечает успехом и ничего не удаляет (`rfr-api/CLAUDE.md`, раздел «Что настоящее, а что мок»). Поэтому `PhotoDeletionTest` выключен через `@Disabled` и проверяет стаб, а не сохранение. Сделайте так, чтобы тест честно падал на баге, а отчет показывал падение как известную проблему со ссылкой на issue.
   1. Заведите в своем форке GitHub issue: шаги, ожидаемое и фактическое поведение, ссылка на строку мока.
   2. Уберите `@Disabled` и подмену `GetFeed`: после удаления и перезагрузки тест проверяет настоящую ленту и падает на баге. Объясните в PR, почему тест со стабом ничего не доказывал.
   3. Настройте в `allurerc.mjs` `resolutions` Allure 3.17: шаблон ссылки на issues вашего форка в `links` и правило `resolution: "issue"` с номером issue. Модель правила — `@allurereport/core-api/dist/resolutions.d.ts` в установке Allure (`rfr-e2e/build/allure/allure3/node_modules`), логика сопоставления — `@allurereport/core/dist/resolutions.js`. Правило должно попадать только в этот баг: выберите matcher (`testCaseId`, `messageRegexp`, `retryHash`, `environment` или их сочетание) и обоснуйте выбор.
   4. Доработайте `failures-plugin.mjs`: падение с resolution попадает в раздел «Известные проблемы» со ссылкой на issue и не считается среди новых падений.
   5. Красная проверка: сломайте `PhotoDeletionTest` по другой причине — новое падение не должно попасть под правило.
2. **⭐ Цена `failures.md` в токенах.** Подготовьте красный прогон из пяти-шести поломок разных видов, сохраните `allure-results` и отчет вне репозитория. Задайте один вопрос «разбери падения последнего прогона» в двух вариантах: A — skill из Б4 и `failures.md`, B — без skill, только папка `allure-results`. Каждый вариант — в новой сессии, той же моделью, по три запуска; расход — из `claude -p "<промпт>" --output-format json` (`usage`, `total_cost_usd`). В PR — таблица токенов, стоимости, числа прочитанных файлов и времени; сверка выводов с эталоном поломок; вывод, во сколько раз и на чем A дешевле B. Экономия не засчитывается, если A ошибается чаще.

## Как сдать

PR в ваш форк. В описании: скриншот Set up и Tear down из Б1, вывод красной проверки Б2, скриншот раздела `data` из Б3, текст skill, список поломок и ответ агента из Б4, что сделал агент и что вы руками.

Проверяем: `./gradlew :rfr-e2e:test` и `./gradlew e2e` зеленые; `./gradlew :rfr-e2e:allureReport` собирает отчет с `failures.md`; поиск пароля тестового пользователя по `allure-results` пуст.
