# Домашнее задание к занятию 01. Сложный старт

Результат сдается пулл-реквестом в ваш форк `rfr`.

ДЗ состоит из двух частей.

- **Базовая часть** повторяет то, что сделано на занятии, на соседних объектах. Все, что в ней создается, нужно следующим занятиям, и из базовых частей всех ДЗ складывается рабочий проект. Публичный API классов задан заранее, придумывать его не нужно. Объем — около 4 часов.
- **Задачи со звездочкой** необязательны: следующие занятия на них не опираются.

## Подготовка

### Свой форк и локальный запуск

1. Сделайте форк [qa-guru/rfr](https://github.com/qa-guru/rfr) в свой GitHub-аккаунт и склонируйте его.
2. Подтяните код занятия из бандла `rfr-l01.bundle` (лежит в материалах занятия) и создайте от него рабочую ветку:

   ```bash
   git fetch ./rfr-l01.bundle v3/l01-first-e2e:v3/l01-first-e2e
   git switch -c hw/01-profile-tests v3/l01-first-e2e
   ```

3. Проверьте окружение: JDK 25, Node.js 22+, Docker.
4. Поднимите стенд. **Не запускайте `localenv.sh`**: он останавливает и удаляет все Docker-контейнеры на машине.

   ```bash
   docker run --name rfr-mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=secret -d mysql:8.4.7
   (cd rfr-auth && ../gradlew bootRun)            # http://localhost:9001, запускать первым
   (cd rfr-api && ../gradlew bootRun)             # http://localhost:8081/graphiql
   (cd rfr-gql-client && npm ci && npm run dev)   # http://localhost:3001
   ```

5. Убедитесь, что тесты работают:

   ```bash
   ./gradlew :rfr-e2e:installPlaywright
   ./gradlew :rfr-e2e:test --tests '*RegistrationTest' --tests '*MainPageTest' --rerun-tasks
   ./gradlew :rfr-e2e:allureReport
   ```

   Оба теста зеленые два прогона подряд, в отчете Allure видны шаги `@Step`. После прогона тестовые пользователи удалены:

   ```sql
   SELECT COUNT(*) FROM `rangiffler-auth`.`user` WHERE username LIKE 'rfr\_%';
   SELECT COUNT(*) FROM `rangiffler-api`.`user`  WHERE username LIKE 'rfr\_%';
   ```

### Агент с нашим skill

Настройте **один** агент на выбор — Claude Code, Cursor, Codex или GigaCode — так, чтобы он видел skill `rfr-page-objects` и Playwright MCP. Проще всего Claude Code: skill и `.mcp.json` уже лежат в проекте.

Skill — это папка с файлом `SKILL.md`: YAML-заголовок с полями `name` и `description` и инструкции в Markdown. Агент читает `description` и сам решает, когда применить skill, или вы вызываете его явно. Поле `name` должно совпадать с именем папки. Исходник skill в проекте один — `.claude/skills/rfr-page-objects/SKILL.md`; если агент ищет skills в другой папке, сделайте символическую ссылку, а не копию, чтобы правила не разъехались.

#### Claude Code

- Установка: `curl -fsSL https://claude.ai/install.sh | bash` (или `npm install -g @anthropic-ai/claude-code`), затем `claude` в корне проекта и вход в аккаунт.
- Skills: проектные — `.claude/skills/<name>/SKILL.md`, личные — `~/.claude/skills/<name>/SKILL.md`. Наш skill уже на месте.
- Вызов: автоматически по `description` или явно — `/rfr-page-objects`.
- MCP: `.mcp.json` в корне проекта подхватывается сам, при первом запуске подтвердите сервер `playwright`.
- Документация: <https://code.claude.com/docs/en/skills>.

#### Cursor

- Установка: скачайте Cursor с <https://cursor.com/download> и откройте папку проекта.
- Skills: `.cursor/skills/`, `.agents/skills/` в проекте и `~/.cursor/skills/`, `~/.agents/skills/` у пользователя. Для совместимости Cursor читает и `.claude/skills/`, так что наш skill подхватится без изменений.
- Вызов: автоматически по `description` или в чате агента — `/` и имя skill.
- MCP: `.cursor/mcp.json` в том же формате, что `.mcp.json`.
- Документация: <https://cursor.com/docs/skills>.

#### Codex

- Установка: `npm install -g @openai/codex`, затем `codex` в корне проекта и вход через аккаунт ChatGPT.
- Skills: `.agents/skills/` от текущей папки до корня репозитория и `~/.agents/skills/` у пользователя. Подключите наш skill ссылкой:

  ```bash
  mkdir -p .agents/skills
  ln -s ../../.claude/skills/rfr-page-objects .agents/skills/rfr-page-objects
  ```

- Вызов: автоматически по `description`, через `/skills` или упоминанием `$rfr-page-objects` в запросе.
- MCP: в `~/.codex/config.toml`

  ```toml
  [mcp_servers.playwright]
  command = "npx"
  args = ["@playwright/mcp@0.0.83", "--isolated"]
  ```

- Документация: <https://developers.openai.com/codex/skills>.

#### GigaCode

- Установка: плагин GigaCode для VS Code или IDE JetBrains (IntelliJ IDEA, GigaIDE) из маркетплейса IDE, вход через GitVerse; включите агентный режим.
- Skills (VS Code): `.gigacode/skills/<name>/SKILL.md` в проекте. Подключите наш skill ссылкой:

  ```bash
  mkdir -p .gigacode/skills
  ln -s ../../.claude/skills/rfr-page-objects .gigacode/skills/rfr-page-objects
  ```

- Вызов: автоматически по `description`; список и отключение skills — в настройках GigaCode, раздел Skills. Если skill не применился, начните новую сессию.
- Для JetBrains и MCP сверьтесь с актуальной документацией: <https://gitverse.ru/docs/ai/ai-assistant-gigacode/gigacode-for-vscode/skills>.

#### Проверка настройки

Спросите агента: «Какие правила skill `rfr-page-objects` относятся к конструктору и проверкам?» и попросите через Playwright MCP перечислить роли и доступные имена элементов на `http://localhost:3001`. Приложите оба ответа к PR.

## Базовая часть

На занятии агент по skill написал `RegistrationPage` по схеме «заполнить → нажать → проверить», а `ProfilePage` умеет только одно — `checkThatUsername`. В ДЗ вы повторяете ту же схему на соседних полях профиля и на форме входа. Код можно писать руками или с агентом; в обоих случаях результат ревьюится по чек-листу skill `rfr-page-objects` и подтверждается прогоном Gradle. Проход сценария через MCP — не запуск теста.

### Б1. `ProfilePage` целиком (1,5 ч)

**Образец с занятия:** `ProfilePage.checkThatUsername(String)` — поле ищется по label, проверка через `assertThat(...).hasValue(...)`; `RegistrationPage` — действия возвращают страницу, на которой оказался пользователь.

**Что сделать.** Допишите в `ui/page/ProfilePage` методы:

```java
public ProfilePage fillFirstName(String value);
public ProfilePage fillSurname(String value);
public ProfilePage selectLocation(String countryName);
public ProfilePage uploadAvatar(Path file);
public ProfilePage clickSave();
public ProfilePage clickReset();
public ProfilePage checkThatFirstName(String value);
public ProfilePage checkThatSurname(String value);
public ProfilePage checkThatLocation(String countryName);
public ProfilePage checkThatAvatarUploaded();
```

Каждый метод с `@Step`, все локаторы — поля, которые создаются в конструкторе.

Локаторы:

| Элемент | Локатор |
|---|---|
| First Name, Surname | `getByLabel("First Name")`, `getByLabel("Surname")` с `setExact(true)` — как `Username` |
| Save, Reset | `getByRole(BUTTON)` с точным именем `Save` и `Reset` |
| Location | `getByRole(COMBOBOX)` с именем `Location`. Пункт списка — `getByRole(OPTION)` с `filter(setHas(getByRole(IMG, имя страны, exact)))`: доступное имя самого option выглядит как «France France», поэтому ищем по флагу внутри |
| Поле загрузки аватара | `getByLabel("Update avatar")`, загрузка — `setInputFiles(file)` |
| Картинка аватара | `img` внутри `getByRole(MAIN)`; после загрузки у нее `src` вида `data:image/...`: `hasAttribute("src", Pattern.compile("^data:image/"))` |

`clickSave()` ждет ответ GraphQL-операции `UpdateUser`, иначе `reload()` в тесте обгонит мутацию (почему — на занятии 7):

```java
page.waitForResponse(
    response -> response.url().endsWith("/graphql")
        && response.request().postData().contains("\"operationName\":\"UpdateUser\""),
    save::click);
```

**Готово, когда:** все методы на месте, ни одного `nth`, XPath или CSS-класса MUI.

### Б2. `test/profile/ProfileTest` (1,5 ч)

**Образец с занятия:** `test/auth/MainPageTest` — пользователь из `@User`, вход через UI, проверка на открытой странице.

**Что сделать.** Класс `test/profile/ProfileTest` с `@DisplayName("Профиль пользователя")` и пятью тестами. Каждый тест входит пользователем из `@User`, открывает профиль, меняет одно значение, нажимает Save, делает `reload()` и проверяет значение. Проверка после `reload()` доказывает, что значение сохранено на сервере, а не осталось в форме.

| Тест | Что проверяет |
|---|---|
| `firstNameSurvivesReload` | имя сохраняется |
| `surnameSurvivesReload` | фамилия сохраняется |
| `locationChangeSurvivesReload` | новая страна сохраняется; страна задана в тесте, без случайного выбора |
| `avatarSurvivesReload` | аватар из `src/test/resources/img/avatar.png` сохраняется (положите туда любой небольшой PNG) |
| `resetRestoresSavedValues` | сохранить имя, ввести другое без Save, нажать Reset — в поле снова сохраненное имя |

Значения имени и фамилии делайте уникальными в каждом тесте, например с суффиксом из `UUID`.

**Готово, когда:** `./gradlew :rfr-e2e:test --tests '*ProfileTest' --rerun-tasks` зеленый два раза подряд.

### Б3. `test/auth/LoginNegativeTest` (40 мин)

**Образец с занятия:** `LoginPage.fillLoginForm` и `clickSignIn()`, который возвращает `MainPage`.

**Что сделать.** В `LoginPage` два метода:

```java
public LoginPage clickSignInRejected();       // тот же клик по Sign in, но пользователь остается на форме входа
public LoginPage checkThatError(String text); // текст ошибки формы
```

Локатор ошибки — `page.locator(".form__error")`. Это исключение из правила 9 skill: шаблон `rfr-auth` выводит ошибку в `<p>` без роли и без label.

Класс `test/auth/LoginNegativeTest` с `@DisplayName("Негативный вход")`:

| Тест | Данные | Ожидаемая ошибка |
|---|---|---|
| `wrongPasswordIsRejected` | пользователь из `@User`, неверный пароль | `Bad credentials` |
| `unknownUserIsRejected` | случайный несуществующий username | `Bad credentials` |

Текст в обоих случаях одинаковый: Spring Security не сообщает, существует ли пользователь.

**Готово, когда:** оба теста зеленые.

### Б4. Два правила в skill `rfr-page-objects` (30 мин, с агентом)

Правила skill растут из ревью. Добавьте в `.claude/skills/rfr-page-objects/SKILL.md` раздел «Из практики ДЗ 1» с двумя правилами:

- **13.** Сохранение проверяется повторным чтением после `reload()`, а не snackbar: snackbar подтверждает ответ API, а не то, что значение записано. Действие Save ждет ответ своей GraphQL-операции.
- **14.** Выпадающий список — по ролям: `combobox` по имени поля, затем `option`. Если доступное имя option дублирует текст, option уточняется вложенным элементом с точным именем, а не `nth`.

Сделайте это с агентом. Промпт:

> Прочитай `.claude/skills/rfr-page-objects/SKILL.md` и мой `ProfilePage`. Добавь в конец skill раздел «Из практики ДЗ 1» с правилами 13 и 14: <тексты правил выше>. Формулировки в стиле существующих правил, по одному предложению на правило плюс короткое «почему». Не меняй другие правила.

Затем проверьте, что агент применяет правила: в новой сессии попросите его сделать ревью `ProfilePage` по skill и убедитесь, что в ответе есть ссылки на правила 13 и 14.

**Готово, когда:** правила в skill, в PR — ответ агента с ревью.

## Задачи со звездочкой

1. **⭐ Негативная регистрация.** По образцу `RegistrationTest` и Б3: тесты «пароли не совпадают» и «username уже занят» (пользователь из `@User`). Методы `RegistrationPage.clickSignUpRejected()` и `checkThatError(String)`, тексты ошибок найдите в шаблонах `rfr-auth`.
2. **⭐ `ProfilePage` от агента без подсказок.** Удалите таблицу локаторов из постановки и попросите агента найти их через Playwright MCP. Сравните его локаторы с таблицей из Б1 и запишите в PR, где он ошибся и почему.
3. **⭐ Второй агент.** Настройте второй агент из списка выше и задайте ему те же вопросы. Сравните ответы.

## Как сдать

PR в ваш форк. В описании:

- ответы агента из проверки настройки и из Б4;
- что сделал агент, что вы руками и чем проверено;
- для задач со звездочкой — их результаты.

Проверяем: `./gradlew :rfr-e2e:test --rerun-tasks` зеленый два раза подряд, после прогона `SELECT` по `rfr_%` в обеих схемах возвращает 0.
