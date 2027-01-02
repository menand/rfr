Подробности — `rfr-auth/README.md`. Проверка, что сервис поднят: `curl http://localhost:9001/.well-known/openid-configuration`.

## Что важно знать

- Регистрация создаёт пользователя только в схеме `rangiffler-auth`. Профиль в `rangiffler-api` появляется при первом `Query.user`.
- `POST /register` требует CSRF-токен той же сессии: сначала `GET /register`. Успех — HTTP 201, ошибка валидации или занятый username — HTTP 400.
- `GET /login` без сохранённого OAuth-запроса уводит на фронтенд. Вход начинается с `/oauth2/authorize` или кнопки Login на фронтенде.
- Ключ подписи RSA, consent и сессии живут в памяти. После перезапуска все выданные токены невалидны.
- OAuth-авторизации хранятся в таблице `oauth2_authorization` (`JdbcOAuth2AuthorizationService`): in-memory хранилище не выдерживает параллельных `POST /oauth2/token`.
- Любое изменение модуля поднимает минорную версию в `build.gradle` один раз на pull request, относительно точки ответвления от `master` (`version = 'X.Y.Z'` → `'X.(Y+1).0'`). Это проверяет хук `Stop` `.claude/hooks/version-bump.sh`, подробности — раздел «Версия» в `README.md`.
