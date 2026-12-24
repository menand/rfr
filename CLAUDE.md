# Rangiffler

Запуск из корня: `bash localenv.sh` (MySQL), `./gradlew runAll` (оба бэкенда) и `npm --prefix rfr-gql-client ci`, затем `npm --prefix rfr-gql-client run dev` (фронтенд). Перед первым UI-прогоном выполни `./gradlew :rfr-e2e:installPlaywright`. `./gradlew e2e` ждёт готовности стенда и запускает UI-тесты. `./gradlew :rfr-e2e:test` без фильтра запускает автономные проверки. Для `./gradlew :rfr-e2e:dbTest` нужна MySQL с миграциями обоих сервисов. Порты и требования есть в [README](README.md#запуск-стенда).

Инструкции модуля: [auth](rfr-auth/CLAUDE.md), [API](rfr-api/CLAUDE.md), [фронтенд](rfr-gql-client/CLAUDE.md), [тесты](rfr-e2e/CLAUDE.md).
