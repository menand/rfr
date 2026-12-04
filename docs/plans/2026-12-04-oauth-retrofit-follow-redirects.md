# План: вход OAuth через Retrofit, OkHttp следует за redirect (`followRedirects(true)`)

Ветка: `v3/l13-oauth-live`. Дата: 2026-12-04. Парный план — [2026-12-04-oauth-retrofit-manual-redirects.md](2026-12-04-oauth-retrofit-manual-redirects.md).

## Цель

`rfr-e2e` получает access token пользователя без браузера: Authorization Code + PKCE через Retrofit 3.0.0 и OkHttp 5.5.1, cookies ведёт `CookieJar`. Один экземпляр OkHttp безопасно используют параллельные тесты.

## Трасса входа (Playwright MCP, пользователь `bee`)

| # | Запрос | Отправленные cookies | Ответ | Set-Cookie |
|---|---|---|---|---|
| 1 | `GET :9001/oauth2/authorize?response_type=code&client_id=client&scope=openid&redirect_uri=http://localhost:3001/authorized&code_challenge=<S256>&code_challenge_method=S256&theme=light` | нет | 302 → `:9001/login` | `JSESSIONID=A; Path=/; HttpOnly; Max-Age=1800`, `rangiffler-theme=light; SameSite=Lax` |
| 2 | `GET :9001/login` | `rangiffler-theme`, `JSESSIONID=A` | 200, HTML, скрытое поле `_csrf` | нет |
| 3 | `POST :9001/login`, form: `_csrf`, `username`, `password` | `JSESSIONID=A` | 302 → `:9001/oauth2/authorize?<те же параметры>&continue` | `JSESSIONID=B` — сессия сменилась |
| 4 | `GET :9001/oauth2/authorize?…&continue` | `JSESSIONID=B` | 302 → `http://localhost:3001/authorized?code=<code>` | `rangiffler-theme` |
| 5 | `GET :3001/authorized?code=…` | те же | 200, HTML фронта | нет |
| 6 | `POST :9001/oauth2/token`, form: `code`, `redirect_uri`, `code_verifier`, `grant_type=authorization_code`, `client_id=client` | `JSESSIONID=B` (серверу не нужен) | 200 JSON: `access_token`, `id_token`, `scope=openid`, `token_type=Bearer`, `expires_in=299` | нет |
| 7 | `POST :8081/graphql`, `Authorization: Bearer <access_token>` | нет | 200, `user.username = bee` | нет |

Выводы из трассы:

- CSRF хранится в сессии: cookie `XSRF-TOKEN` нет, `_csrf` берётся из HTML `/login` и действует только со своим `JSESSIONID`.
- После входа `JSESSIONID` меняется (защита от session fixation). Ручное ведение cookies ломается именно здесь, `CookieJar` переживает это сам.
- Страницы согласия нет: при `scope=openid` сервер её пропускает, хотя `require-authorization-consent: true`. С `profile` после шага 4 появится consent и понадобится ещё один POST.
- Клиент публичный: на `/oauth2/token` нет `Authorization`, только `client_id` и PKCE. Фронт не шлёт `state` и `nonce`, сервер их не требует.
- Неверный пароль: `302 → /login?error`.
- `expires_in=299`, хотя в `application.yml` 30 минут; на план не влияет.

## Потокобезопасность

`OkHttpClient`, `Retrofit` и созданные ими интерфейсы потокобезопасны. Опасны cookies: все входы идут на один хост `localhost:9001`, и общий jar перезапишет `JSESSIONID` одного потока другим. Поток A отправит свой `_csrf` в сессию потока B и получит 403, а в худшем случае — код чужого пользователя. Cookies принадлежат входу, а не клиенту.

Варианты изоляции:

1. **Корневой `OkHttpClient` и jar на вход (рекомендуется).** На каждый вход: `root.newBuilder().cookieJar(<новый jar>).build()` и `retrofit.newBuilder().client(…).build().create(AuthApi.class)`. Производный клиент делит с корневым пул соединений, диспетчер, таймауты и перехватчики — так OkHttp рекомендует настраивать клиент. Цена — лёгкий объект клиента и Retrofit на вход.
2. **Строго один клиент, cookies в request tag.** Network interceptor берёт хранилище cookies входа из тега запроса (`@Tag` в методах Retrofit); теги переживают redirect, поэтому перехватчик видит каждый шаг. Минус: это не `CookieJar`, и `@Tag` попадает в каждый метод API.
3. **Один клиент, `CookieJar` на `ThreadLocal`.** Нарушает правило 9 README `rfr-e2e` и ломается на `enqueue`. Отвергнут.

Хранилище cookies на вход:

- `JavaNetCookieJar(new CookieManager(null, ACCEPT_ALL))` — зависимость `okhttp-java-net-cookiejar:5.5.1`; поведение для домена `localhost` подтвердить тестом;
- или свой jar на `okhttp3.Cookie`: потокобезопасная коллекция, отбор через `Cookie.matches(url)`, удаление истёкших.

PKCE: verifier — 32 байта `SecureRandom` в base64url без `=`, challenge — `base64url(SHA-256(verifier))`. `MessageDigest` не потокобезопасен — новый на каждый вызов.

## Шаги

1. `GET /oauth2/authorize?…` (`Call<ResponseBody>`). OkHttp проходит `302 → /login`; jar запоминает `JSESSIONID` с промежуточного 302. Ответ — HTML `/login`, из него берётся `_csrf`.
2. `POST /login` (`@FormUrlEncoded`: `_csrf`, `username`, `password`). OkHttp проходит всю цепочку `302 → authorize?continue → 302 → :3001/authorized?code=…` и на 302 сам меняет POST на GET. Код — `response.raw().request().url().queryParameter("code")`. Итоговый URL `/login?error` — немедленная ошибка с понятным сообщением.
3. `POST /oauth2/token` (form) возвращает record с токенами.

## Цена варианта

- Последний переход идёт на `:3001`: фронт должен быть поднят, тест скачивает лишний HTML.
- Обход — network interceptor, который отвечает на `redirect_uri` пустым 200 без похода во фронт. Это подмена ответа, решение принимается осознанно.
- Промежуточные ответы скрыты, видны только через `priorResponse()`.

Плюс — минимум кода: один вызов на шаг.

## Тесты

- Вход возвращает access token с `sub` = username и `aud` = `rangiffler-api`; `Query.user` с этим токеном возвращает того же пользователя.
- Неверный пароль даёт понятную ошибку, а не NPE на пустом `code`.
- Гонка: `Math.max(ProcessorCount, 3)` одновременных входов разных пользователей через один корневой клиент, десять повторов; у каждого потока `sub` совпадает со своим пользователем.

## Открытые вопросы

1. Изоляция cookies: вариант 1 (`newBuilder` + jar на вход) или вариант 2 (строго один экземпляр через `@Tag`)?
2. Хранилище: `JavaNetCookieJar` с новой зависимостью или свой jar на `okhttp3.Cookie`?
3. `_csrf` из HTML: регулярное выражение или jsoup?
4. JSON-конвертер ответа `/oauth2/token`: свой на Jackson 3, `converter-jackson` на Jackson 2 или строка и разбор Jackson 3.
5. Пакет: ни один пакет из таблицы README `rfr-e2e` не подходит (`network` — транспорт фронта со стабами GraphQL). Нужен новый, например `oauth`, со строкой в README.
6. Тег тестов клиента: им нужен стенд, а задача `test` исключает только `ui`. Тег `ui` или отдельный?
7. Фронт на последнем переходе: требовать поднятый фронт или ставить перехватчик на `redirect_uri`?

## Что подтверждено

- Браузером через MCP: цепочка запросов, смена `JSESSIONID`, отсутствие consent при `scope=openid`, `/login?error` при неверном пароле.
- По документации OkHttp, без запуска: смена POST на GET на 302, сохранение cookies на каждом шаге redirect, сохранение тегов в follow-up.
