# Домашнее задание к занятию 13. OAuth2, OIDC, PKCE и OAuthClient

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** опирается на `OAuthClient` с занятия: вы проверяете, что лежит в токенах `rfr-auth`, и учите `@User` создавать пользователя с нужными правами. Публичный API новых классов задан заранее, придумывать его не нужно. Объем — около 3,5 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

Вход через API в тестах (`@ApiLogin` и его расширение) — тема следующего занятия. В этом ДЗ тесты получают токены, вызывая `OAuthClient` прямо в теле теста.

## Код занятия

Начать ДЗ можно одним из двух способов.

**Из бандла.** Бандлы предыдущих занятий уже применены. Подтяните код занятия из бандла `rfr-l13.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

```bash
git fetch ./rfr-l13.bundle v3/l13-oauth-live:v3/l13-oauth-live
git switch -c hw/13-oauth v3/l13-oauth-live
```

**Вручную, без бандла.** Повторите за преподавателем все, что было написано на занятии, в своей ветке от результата ДЗ 12. Перед началом задач ваш проект должен совпадать с состоянием на конец занятия:

- в `rfr-e2e/build.gradle` есть Retrofit `3.0.0`, OkHttp `5.5.1` через `okhttp-bom` и `okhttp-java-net-cookiejar`;
- пакет `auth` в `rfr-e2e`: `auth.client.OAuthClient.login(username, password)` проходит `/oauth2/authorize` → `/login` → `/oauth2/authorize?continue` → `/oauth2/token` с PKCE, редиректы вручную (`followRedirects(false)`), и возвращает `Tokens` (`accessToken()`, `idToken()`);
- один `OAuthClient` безопасно используют параллельные тесты: каждый `login` создает свой `JavaNetCookieJar`, передает его в request tag, а network interceptor `TaggedCookies` подставляет и сохраняет cookies тега;
- `rfr-auth` хранит авторизации в MySQL (`JdbcOAuth2AuthorizationService`, миграция `V2__oauth2_authorization.sql`), `AccessTokenCustomizer` собирает claims `aud` и `authorities` в `ArrayList`;
- в `rfr-e2e/README.md` в таблице «Архитектура» есть строка про пакет `auth`.

Если что-то не сходится, сверьтесь с бандлом или записью занятия, иначе задачи могут не лечь на ваш код.

## Общие правила

- Тесты, которым нужен поднятый стенд, помечаются `@Tag("ui")`, как и на занятии, даже если браузер им не нужен: иначе задача `e2e` их не запустит.
- Токены не попадают в Allure и в сообщения об ошибках целиком: `toString` объектов с токенами значения не показывает.
- Пользователей создает только `@User`; токен тест получает через `new OAuthClient().login(user.username(), user.password())`.

## Базовая часть

### Б1. Claims токенов (1,5 ч)

**Образец с занятия:** на занятии мы разобрали в DevTools, что `rfr-auth` выдает два токена: access token для `rfr-api` и `id_token` для фронта. По `AccessTokenCustomizer` и `application.yaml` `rfr-auth` известно, что должно быть внутри. Проверьте это тестами.

**Что сделать.**

1. Объект claims JWT без проверки подписи: подпись проверяет `rfr-api`, тесту нужно содержимое. Разберите payload сами (base64url + Jackson 3, `JsonMapper.shared()`) или через nimbus `JWTParser`.

   ```java
   package io.student.rangiffler.auth;

   public final class TokenClaims {
     public TokenClaims(String token);
     public String subject();
     public List<String> audience();     // aud бывает строкой и массивом, всегда возвращается списком
     public List<String> authorities();  // пустой список, если claim нет
     public Duration lifetime();         // exp − iat
   }
   ```

   Payload разбирается один раз, а не при каждом вызове метода. Токен с числом частей, отличным от трех, — `IllegalStateException` с понятным сообщением.

2. Тесты в `test/auth/TokenClaimsTest` с `@User TestUser user`:
   - access token выдан пользователю: `sub` — его username, `aud` — `rangiffler-api`;
   - в access token права пользователя по умолчанию: `authorities` — `read` и `write`;
   - access token живет 30 минут, как настроено в `application.yaml` `rfr-auth`;
   - `id_token` выдан фронту: `aud` — `client`, claim `authorities` в нем нет.

3. Тест на 30 минут покраснеет. Это не ошибка теста: найдите причину в `rfr-auth` и исправьте ее. Подсказка: сравните ключи под `client.oidc-client` в `application.yaml` со свойствами Spring Boot для Authorization Server.

**Ритм.** Сначала коммит `test(e2e): …` с красным тестом и вывод падения в PR, затем отдельный коммит `fix(auth): …` с исправлением. Тест не правится, чтобы позеленеть. Изменение `rfr-auth` поднимает его минорную версию, если в вашем PR она еще не поднята (хук `version-bump.sh`).

**Вопросы, на которые нужно ответить в PR:**

- Почему Spring Boot не сообщил о неверном ключе при старте `rfr-auth`?
- Почему тест, который читает claims без проверки подписи, все равно доказывает поведение `rfr-auth`?
- Чем `aud` access token отличается от `aud` у `id_token` и почему `rfr-api` отклоняет `id_token`?

**Готово, когда:** `TokenClaimsTest` зеленый; в истории PR красный тест идет раньше исправления; в PR есть вывод красного прогона.

### Б2. `@User(authorities)` и ошибка `rfr-api` без нужного права (2 ч)

**Образец с занятия:** `rfr-api` проверяет права из claim `authorities`: запросы (`Query`) требуют `read`, мутации (`Mutation`) — `write` (`@PreAuthorize` на контроллерах). Сейчас `@User` всегда создает пользователя с обоими правами, поэтому проверить отказ нечем.

**Что сделать.**

1. Права как значения предметной области:

   ```java
   package io.student.rangiffler.domain;

   public enum Authority {
     READ,   // toString() → "read"
     WRITE   // toString() → "write"
   }
   ```

   `toString` возвращает значение из таблицы `authority`, чтобы в шагах Allure было видно `read`, а не `READ` (правило 15 skill `rfr-test-review`).

2. Атрибут `@User`:

   ```java
   Authority[] authorities() default {Authority.READ, Authority.WRITE};
   ```

   Пустой массив разрешен: это пользователь без прав. Повтор права (`{READ, READ}`) — `IllegalArgumentException` из конструктора `UserRequest`, до первого SQL (правило 7 skill `rfr-test-data`).

3. Новое предусловие — новый декоратор (правило 4 skill `rfr-test-data`). `SingleUserFixture` по-прежнему создает пользователя с `read` и `write`; декоратор над `origin` удаляет права, которых нет в наборе:

   ```java
   package io.student.rangiffler.data.fixture;

   public final class UserWithAuthoritiesFixture implements UserFixture {
     public UserWithAuthoritiesFixture(UserFixture origin, Set<Authority> authorities);
   }
   ```

   `UserRequest.fixture()` добавляет декоратор, только если набор отличается от набора по умолчанию. SQL — только в объекте строки `data/db/AuthorityGrant(username, authority)` с `create`/`delete`/`exists` и файлах `sql/auth/*-authority.sql` по образцу соседних. `close()` декоратора закрывает `origin`, а `AuthAccount.delete()` уже удаляет все права пользователя.

4. Мишень `@ProbeTarget` в `jupiter/probe/UserExtensionTest` для нового атрибута (правило 8 skill `rfr-test-data`): после `@User(authorities = READ)` у пользователя есть `read` и нет `write` (через `exists()` объекта строки), а после теста строк пользователя нет.

5. Вызов `rfr-api` с токеном. Ошибки GraphQL приходят с HTTP 200 в `errors`, тип ошибки — в `extensions.classification`. Клиент повторяет устройство `OAuthClient`: Retrofit-интерфейс, один `OkHttpClient` на все потоки, тело ответа разбирает Jackson 3.

   ```java
   package io.student.rangiffler.api;

   interface GraphQlApi {
     @POST("graphql")
     Call<ResponseBody> execute(@Header("Authorization") String authorization, @Body RequestBody body);
   }

   public final class GraphQlClient {
     public GraphQlClient();
     public GqlResponse execute(String accessToken, String query);
   }

   public final class GqlResponse {
     public int status();
     public Optional<String> classification();  // extensions.classification первой ошибки
     public JsonNode data();
   }
   ```

   Пакет `api` новый: добавьте его строку в таблицу «Архитектура» `rfr-e2e/README.md` с тем, что в нем лежит и от чего он не зависит (без JUnit, SQL, локаторов и `ui`).

6. Тесты в `test/auth/AuthoritiesTest`:
   - в access token пользователя `@User(authorities = Authority.READ)` только `read` (через `TokenClaims` из Б1);
   - пользователь только с `read` читает свой профиль: `query { user { username } }` возвращает его username, ошибок нет;
   - пользователь только с `read` не может изменить профиль: мутация `user(input: {firstname: …})` возвращает HTTP 200, `classification` `FORBIDDEN` и `data` `null`;
   - пользователь только с `write` не может прочитать профиль (`FORBIDDEN`), но может его изменить;
   - пользователь без прав получает `FORBIDDEN` и на запрос, и на мутацию — одним параметризованным тестом, без циклов в теле.

**Вопросы, на которые нужно ответить в PR:**

- Почему отказ в праве приходит как HTTP 200 с `FORBIDDEN`, а запрос без токена — как `UNAUTHORIZED`? Где в `rfr-api` и Spring for GraphQL это решается?
- Почему права удаляет декоратор, а не флаг в `SingleUserFixture`?
- Что увидит тест, если `rfr-api` перестанет проверять `write` у мутаций? Какой из ваших тестов это поймает?

**Готово, когда:** `AuthoritiesTest` и `UserExtensionTest` зеленые; после прогона в `rangiffler-auth.user`, `rangiffler-auth.authority`, `rangiffler-api.user` нет строк `rfr_%`; строка про пакет `api` есть в README.

## Задачи со звездочкой

### З1. `id_token` против `rfr-api`

Отправьте `id_token` вместо access token в `/graphql`. Докажите тестом, что `rfr-api` отвечает HTTP 401 (а не 200 с `errors`), и разберите заголовок `WWW-Authenticate`: какая ошибка в нем названа и какой claim ее вызвал. `GqlResponse.status()` для этого уже есть; если для заголовка нужен новый метод, добавьте его и объясните зачем.

### З2. Права после выдачи токена

Выдайте пользователю токен с `read` и `write`, затем удалите у него `write` в базе объектом `AuthorityGrant`. Докажите двумя тестами:

- старый токен по-прежнему проходит мутацию;
- новый `login` того же пользователя получает `FORBIDDEN`.

Объясните в PR, почему так происходит с JWT и как с этим связано время жизни токена из Б1.

## AI

Изменения в `jupiter` и `data` из Б2 отдайте на ревью subagent'у `test-reviewer` (`.claude/agents/test-reviewer.md`, skill `rfr-test-review`): кто владеет пользователем с урезанными правами, остаются ли строки `authority`, если `create()` декоратора упал посередине, не зависит ли extension от порядка декораторов. Каждое замечание проверьте запуском или строкой кода, исправьте подтвержденные и запишите неверные.

Для Б1 попросите агента найти причину красного теста на 30 минут, показав ему только вывод падения и `application.yaml`. Сравните его ответ со своим.

## Как сдать

PR в ваш форк. В описании: вывод красного теста из Б1 и ответы на вопросы, ответы на вопросы из Б2, итоги ревью `test-reviewer`, что сделал агент и что вы руками.

Проверяем: `./gradlew :rfr-e2e:test` зеленый; `./gradlew e2e` зеленый в 4 потока; в истории PR красный тест TTL раньше исправления `rfr-auth`; токены не видны в Allure; `@User` без атрибута `authorities` создает пользователя с `read` и `write`, как раньше.
