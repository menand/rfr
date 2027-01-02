# ДЗ 14. API-тесты rfr-auth и вход через API

Ветка `home_work_14` ответвлена от `home_work_13` на `f485985`. Коммит `24819e9` объединяет код урока `v3/l14-apilogin-live` и наши фикстуры, проверки прав и тесты с несколькими контекстами. Тесты JWT и GraphQL из ДЗ 13 теперь запускаются по `@ApiTest`.

## Б1. Вход в браузере

**Вход для подготовки.** Переведены на `@ApiLogin @User` с открытием страницы через `open()`.

- `ProfileTest` — `firstNameSurvivesReload`, `surnameSurvivesReload`, `locationChangeSurvivesReload`, `avatarSurvivesReload`, `resetRestoresSavedValues`.
- `CountryListTest.matchesDirectory`, `CountryListUpdateTest.showsTemporaryCountry`, `ProfileVisualTest.profileMatchesBaseline` в двух темах. Стаб имени пользователя установлен до открытия профиля. Удалён `ProfileLogin`.
- `MainPageTest.loginKeepsOtherContextGuest` проверяет изоляцию гостевого окна. Вход основного пользователя служит предусловием.
- При слиянии урока тот же способ применён к нашим дополнительным тестам People и My Travels, включая `FriendshipPreconditionTest`. Второй авторизованный контекст открывает `UserSessionFixture` через `TokenLogin`.

**Вход как предмет проверки.** Форма сохранена в `MainPageTest.preparedUserCanLogin`, `LoginNegativeTest.wrongPasswordIsRejected`, `LoginNegativeTest.unknownUserIsRejected` и `RegistrationTest.registeredUserCanLogin`. Последний проверяет реальный вход только что зарегистрированного пользователя.

**Исключения из Б1.** В `LogoutIsolationTest.logoutKeepsOtherContextSignedIn` основной пользователь берётся из `bob.user()`. В `FriendshipActionsTest` это связанный пользователь из фикстуры второй сессии. Форму используют `acceptedInvitationMakesFriends`, `declinedInvitationLeavesSender`, `cancelledInvitationLeavesAddressee`, `friendRemovedByRequesterDisappearsForAddressee` и `friendRemovedByAddresseeDisappearsForRequester`. Отдельный параметр `@User` создал бы другой аккаунт.

## Б2 и З1. Отзыв без token

[Issue #16](https://github.com/menand/rfr/issues/16). Параметр обязателен по [RFC 7009 §2.1](https://www.rfc-editor.org/rfc/rfc7009#section-2.1). Правила ответа описаны в [RFC 7009 §2.2.1](https://www.rfc-editor.org/rfc/rfc7009#section-2.2.1) и [RFC 6749 §5.2](https://www.rfc-editor.org/rfc/rfc6749#section-5.2).

В `cdafa87` добавлен тест. Вывод `./gradlew :rfr-e2e:apiTest --tests '*RevokeErrorsTest.rejectsMissingToken'` и сообщение из JUnit XML до исправления приведены ниже.

```text
API rfr-auth: ошибки /oauth2/revoke > Отзыв без обязательного параметра token возвращает invalid_request FAILED
    java.lang.AssertionError at RevokeErrorsTest.java:26
1 test completed, 1 failed
java.lang.AssertionError: Expected Response 400 to POST http://localhost:9001/oauth2/revoke to have invalid_request at $.error but was invalid_grant, body: {"error":"invalid_grant"}
```

Статус 400 совпал. Первой упала `hasJsonPath`, до `matchesSpec` цепочка не дошла. **Самостоятельно схема это отклонение пропускает.** Временная проверка только `hasStatus(400).matchesSpec(spec)` на том же неисправленном сервере прошла. В `RevocationError.error.enum` присутствуют и `invalid_grant`, и `invalid_request`. Валидатор сверяет ответ по методу, пути и статусу. Он не связывает отсутствие поля формы с конкретным кодом ошибки.

Конвертер распознавал POST на `/oauth2/revoke`, но провайдер повторно определял вид запроса по наличию `token`. Без параметра провайдер возвращал null. Следующий `PublicClientAuthenticationProvider` вызывал `CodeVerifierAuthenticator.authenticateRequired`. Запрос не является обменом кода авторизации, поэтому обязательная проверка PKCE завершалась `invalid_grant`. Проверка параметров отзыва не выполнялась.

Коммит `05f4da6` добавляет только `@Disabled` со ссылкой на #16. В `8af4e95` конвертер создаёт отдельный тип `RevocationClient` для публичного клиента на пути отзыва. Провайдер поддерживает только этот тип. После проверки клиента штатный `OAuth2TokenRevocationAuthenticationConverter` проверяет обязательный параметр. Версия auth поднята с 1.2.0 до 1.3.0. В этом же коммите тест включён обратно без изменения ожиданий.

## Б3. Что проверяет matchesSpec

В таблице сгруппированы методы с одинаковым контрактом. Учтены все 49 вызовов до правки, включая пять отключённых тестов. Для протокольных ответов оставлена обязательная сверка по общему правилу ДЗ. Если текущее описание ответа уже покрыто явными проверками, это отмечено отдельно.

| Тест и метод | Эндпоинт | Что добавляет matchesSpec | Решение |
|---|---|---|---|
| AuthorizationCodeFlowTest.showsLoginFormForAuthorizationRequest, LoginErrorsTest.reportsBadCredentials | GET /login | Только text/html. Скрытое поле и сообщение проверяет тест | Заменить явной проверкой Content-Type |
| AuthorizationCodeFlowTest.resumesAuthorizationRequestAfterLogin | POST /login | Непустой Location уже нужен для проверки code_challenge | Убрать |
| LoginErrorsTest.rejectsWrongPassword, rejectsUnknownUser | POST /login | redirectsTo уже проверяет 302 и конечный URL | Убрать |
| LoginErrorsTest.redirectsLoginPageWithoutOAuthRequestToFront | GET /login | То же | Убрать |
| CsrfAndSessionTest.forbidsLoginWithoutCsrf, forbidsLoginWithForgedCsrf, forbidsLoginWithCsrfOfAnotherSession | POST /login | Тип ответа 403 | Проверять text/html явно |
| CsrfAndSessionTest.forbidsRegistrationWithoutCsrf, forbidsRegistrationWithCsrfOfAnotherSession | POST /register | Тип ответа 403 | Проверять text/html явно |
| RegistrationApiTest.showsRegistrationForm | GET /register | Тип ответа 200 | Проверять text/html явно |
| RegistrationApiTest.registersNewUser | POST /register | Тип ответа 201 | Проверять text/html явно |
| RegisterErrorsTest.rejectsInvalidForm, rejectsExistingUsername | POST /register | Тип ответа 400, без проверки сообщения | Проверять text/html явно |
| AuthorizationCodeFlowTest.redirectsToLoginWithoutSession, CsrfAndSessionTest.sendsStaleSessionToLogin, LogoutTest.endsAuthServerSession | GET /oauth2/authorize | Обязательный Location. Точный адрес уже проверен через redirectsTo | Оставить по правилу OAuth |
| AuthorizationCodeFlowTest.returnsCodeWithStateToClient, issuesCodeForLiveSessionWithoutLogin, AuthorizeErrorsTest.redirectsParameterErrorToClient | GET /oauth2/authorize | Location требуется схемой. Параметры state или error проверяет тест | Оставить по правилу OAuth |
| AuthorizeErrorsTest.rejectsUnverifiedClientWithErrorPage | GET /oauth2/authorize | Тип text/html для ошибки 400 без редиректа | Оставить для ответа OAuth |
| ConsentTest.asksConsentForProfileScope | GET /oauth2/authorize | Тип text/html для 200. Выбор scope проверяется отдельно | Оставить для ответа OAuth |
| ConsentTest.returnsCodeAfterConsent | POST /oauth2/authorize | Обязательный Location, уже используемый для проверки state | Оставить по правилу OAuth |
| AuthorizationCodeFlowTest.exchangesCodeForTokens | POST /oauth2/token | JSON, варианты TokenResponse, обязательный access_token, типы полей, Cache-Control с no-store и Pragma с no-cache | Оставить |
| TokenErrorsTest.rejectsUnknownCode, rejectsForeignVerifier, rejectsForeignRedirectUri, rejectsReusedCode, rejectsMissingClientId | POST /oauth2/token | JSON TokenError, допустимые error и формат дополнительных полей | Оставить |
| TokenErrorsTest.rejectsUnknownClient, rejectsMissingVerifier | POST /oauth2/token | JSON InvalidClientError для 401. WWW-Authenticate здесь опционален | Оставить |
| RevokeErrorsTest.rejectsMissingToken | POST /oauth2/revoke | JSON RevocationError. Выбор конкретного error доказывает hasJsonPath | Оставить |
| RevokeErrorsTest.acceptsUnknownToken, RevokeTest.revokesAccessToken | POST /oauth2/revoke | Для 200 описан только статус, дополнительной проверки тела нет | Оставить по правилу OAuth |
| RevokeErrorsTest.rejectsUnknownClient, rejectsMissingClientId | POST /oauth2/revoke | JSON InvalidClientError для 401 | Оставить |
| UserinfoTest.returnsSubjectOfAccessToken, RegistrationApiTest.registeredUserLogsIn | GET /userinfo | JSON UserInfo с обязательным непустым строковым sub | Оставить |
| UserinfoErrorsTest.rejectsMalformedToken, rejectsMissingToken, RevokeTest.rejectsRevokedTokenAtUserinfo | GET /userinfo | Обязательный WWW-Authenticate и шаблон Bearer с начала строки, сверх поиска подстроки | Оставить |
| LogoutTest.redirectsToPostLogoutUriWithState, redirectsWithoutSession | GET /connect/logout | Location, уже проверенный через redirectsTo | Оставить по правилу OIDC |
| LogoutErrorsTest.rejectsMalformedIdTokenHint, rejectsLogoutWithoutHint | GET /connect/logout | Тип text/html для ошибки 400. Заголовок страницы проверяется отдельно | Оставить для ответа OIDC |
| DiscoveryTest.publishesOpenIdProviderMetadata | GET /.well-known/openid-configuration | Схема метаданных OIDC, обязательные поля, адреса и поддерживаемые методы | Оставить |
| DiscoveryTest.publishesAuthorizationServerMetadata | GET /.well-known/oauth-authorization-server | Схема метаданных OAuth сверх значения issuer | Оставить |
| DiscoveryTest.publishesSigningKeys | GET /oauth2/jwks | JSON JwkSet и структура ключей | Оставить |

**Как проверять форму.** Временная проба подтвердила, что строка `no form` с типом text/html проходит схему GET /login. Схема не разбирает DOM. Даже подстрока `name="_csrf"` может оказаться в комментарии. На уровне API полезно извлечь непустой токен и отправить его с cookies той же сессии. В браузере через Page Object проверяется реальный вход с заполнением полей. Эти проверки дополняют друг друга.

**Граница контракта.** /login и /register описывают поведение приложения. Их удобно оставить в общей спецификации под тегом Application для документации статусов, переходов и типов содержимого. При переносе в отдельную спецификацию нужно выбирать нужный валидатор и поддерживать оба документа. Удаление лишит клиентов описания этих операций. Явные тесты продолжат работать.

**Смена типа ответа.** Временная проба с неизменным HTML и заголовком application/json воспроизвела отказ обеих проверок. В showsLoginFormForAuthorizationRequest и reportsBadCredentials раньше ошибку ловил matchesSpec, теперь её ловит hasHeaderContaining. Если изменится и содержимое, первой может упасть проверка подстроки.

## З2. Проверки ApiLoginExtension

Три мишени EngineTestKit проверяют пропущенную `@User`, параметр типа String и два входа. До проверки конфигурации наблюдатель подтверждает наличие аккаунтов и профилей и публикует логины. Первая мишень содержит дополнительного контрольного пользователя. После ожидаемого `ExtensionConfigurationException` проверяются сообщение, непустые имена и отсутствие каждой созданной записи. Браузер этим пробам не нужен.

## Ревью и вклад

Codex объединил ветки, реализовал задачи, воспроизвёл дефект и оформил issue с разрешения владельца. Ручных изменений кода пользователем не было. При ревью агент test-reviewer указал на риск утечки аккаунтов при неожиданно успешной негативной регистрации. Теперь регистрационные сценарии назначают очистку через forRegistration до отправки формы. В повторном ревью замечаний к пробам и регистрации не было.

Запрос входа задаёт Accept-Language: en, поскольку тест проверяет английское сообщение Spring Security. В Allure ограничены тела HTTP, скрыты секреты и исключено логирование URL с id_token_hint. Проверки на стенде выполнялись на macOS с Chromium и MySQL.

## Итоги проверки

| Команда | Прошло | Пропущено | Упало |
|---|---:|---:|---:|
| `./gradlew :rfr-e2e:test` | 63 | 0 | 0 |
| `./gradlew :rfr-e2e:dbTest` | 29 | 0 | 0 |
| `./gradlew :rfr-e2e:apiTest` | 66 | 5 | 0 |
| `./gradlew e2e -Drfr.threads=4` | 151 | 5 | 0 |

Общий прогон за 1 мин 5 с включает те же 66 успешных API-сценариев и 85 браузерных. Пропущены пять тестов, отключённых в исходном коде урока. Два относятся к метаданным discovery, два к отсутствующему телу 401 и один к заголовку WWW-Authenticate после отзыва. Сценарий удаления фото с тегом `known-issue` исключён штатным фильтром Gradle. Тест по #16 включён и проходит. Повторный запрос curl подтвердил HTTP 400 с `error=invalid_request`.

После завершения в MySQL осталось ноль тестовых аккаунтов, прав, профилей, связей и OAuth-авторизаций. Поиск полных JWT, сгенерированных паролей и значений JSESSIONID в 999 файлах Allure итогового прогона совпадений не дал.
