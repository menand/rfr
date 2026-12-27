# Б1. Шаги Allure при проверке таблицы Friends

Из каждого результата взяты шаги начала входа и проверки владельца, статус теста и строки ошибки. В столбцах владельцев указаны номер потока ForkJoinPool, тестовый логин и identityHashCode страницы. Номер прогона начинается с единицы внутри каждого режима.

| Модель | Потоки | Прогон | Метод | Login | Фактический владелец | Итог |
|---|---:|---:|---|---|---|---|
| page | 1 | 1 | oneFriend | 1/rfr_cb70f928/656067158 | 1/rfr_cb70f928/656067158 | OK |
| page | 1 | 1 | noFriends | 1/rfr_c6912708/43049323 | 1/rfr_c6912708/43049323 | OK |
| page | 1 | 1 | noFriendsEither | 1/rfr_e5f9f452/965139782 | 1/rfr_e5f9f452/965139782 | OK |
| page | 4 | 1 | noFriendsEither | 2/rfr_39378f29/1307729623 | 1/rfr_04928f7a/307251379 | A |
| page | 4 | 1 | noFriends | 3/rfr_922a7885/919234008 | 1/rfr_04928f7a/307251379 | A |
| page | 4 | 1 | oneFriend | 1/rfr_04928f7a/307251379 | 1/rfr_04928f7a/307251379 | OK |
| page | 4 | 2 | oneFriend | 1/rfr_2f4404ff/1278904322 | 1/rfr_2f4404ff/1278904322 | OK |
| page | 4 | 2 | noFriends | 3/rfr_21b21ae0/492409541 | 1/rfr_2f4404ff/1278904322 | A |
| page | 4 | 2 | noFriendsEither | 2/rfr_58652e79/991848091 | 1/rfr_2f4404ff/1278904322 | A |
| page | 4 | 3 | noFriendsEither | 2/rfr_f9cccd3c/1835625545 | 1/rfr_30b606b8/126430700 | A |
| page | 4 | 3 | oneFriend | 1/rfr_30b606b8/126430700 | 1/rfr_30b606b8/126430700 | OK |
| page | 4 | 3 | noFriends | 3/rfr_50e2ab8d/775816707 | 1/rfr_30b606b8/126430700 | A |
| page | 4 | 4 | oneFriend | 1/rfr_c11adbb6/316677087 | 1/rfr_c11adbb6/316677087 | OK |
| page | 4 | 4 | noFriendsEither | 2/rfr_18f0d1ed/978961413 | 1/rfr_c11adbb6/316677087 | A |
| page | 4 | 4 | noFriends | 3/rfr_d9337cdb/1149960080 | 1/rfr_c11adbb6/316677087 | A |
| page | 4 | 5 | oneFriend | 1/rfr_8f1a6e78/1388994628 | 1/rfr_8f1a6e78/1388994628 | OK |
| page | 4 | 5 | noFriendsEither | 2/rfr_66ceeb66/1437449512 | 1/rfr_8f1a6e78/1388994628 | A |
| page | 4 | 5 | noFriends | 3/rfr_5172584f/1520844848 | 1/rfr_8f1a6e78/1388994628 | A |
| locator | 1 | 1 | oneFriend | 1/rfr_d1101e32/249014285 | 1/rfr_d1101e32/249014285 | OK |
| locator | 1 | 1 | noFriends | 1/rfr_f4a03505/641955488 | 1/rfr_d1101e32/249014285 | C |
| locator | 1 | 1 | noFriendsEither | 1/rfr_bc6013d1/2040201521 | 1/rfr_d1101e32/249014285 | C |
| locator | 4 | 1 | oneFriend | 1/rfr_e6892d4a/128160714 | 3/rfr_a9759bd1/710928965 | B |
| locator | 4 | 1 | noFriends | 3/rfr_a9759bd1/710928965 | 3/rfr_a9759bd1/710928965 | OK |
| locator | 4 | 1 | noFriendsEither | 2/rfr_3b254f03/1951620112 | 3/rfr_a9759bd1/710928965 | Ложный успех |
| locator | 4 | 2 | noFriends | 1/rfr_ab3b26eb/2052166067 | 1/rfr_ab3b26eb/2052166067 | OK |
| locator | 4 | 2 | oneFriend | 2/rfr_9ae1724c/2146636023 | 1/rfr_ab3b26eb/2052166067 | B |
| locator | 4 | 2 | noFriendsEither | 3/rfr_025b2f68/1050409992 | 1/rfr_ab3b26eb/2052166067 | Ложный успех |
| locator | 4 | 3 | oneFriend | 2/rfr_817341b0/1256832053 | 3/rfr_8c6d629a/820307590 | B |
| locator | 4 | 3 | noFriends | 1/rfr_bb478545/32780016 | 3/rfr_8c6d629a/820307590 | Ложный успех |
| locator | 4 | 3 | noFriendsEither | 3/rfr_8c6d629a/820307590 | 3/rfr_8c6d629a/820307590 | OK |
| locator | 4 | 4 | noFriends | 1/rfr_2db4014c/114812518 | 3/rfr_a0f13f9b/616413774 | Ложный успех |
| locator | 4 | 4 | noFriendsEither | 3/rfr_a0f13f9b/616413774 | 3/rfr_a0f13f9b/616413774 | OK |
| locator | 4 | 4 | oneFriend | 2/rfr_61dd793b/2079270023 | 3/rfr_a0f13f9b/616413774 | B |
| locator | 4 | 5 | noFriendsEither | 3/rfr_0ad6a708/108805178 | 1/rfr_f5515ae5/1013555407 | Ложный успех |
| locator | 4 | 5 | oneFriend | 2/rfr_719ab851/1655301434 | 1/rfr_f5515ae5/1013555407 | B |
| locator | 4 | 5 | noFriends | 1/rfr_f5515ae5/1013555407 | 1/rfr_f5515ae5/1013555407 | OK |

* **A** — `Locator expected to be visible`, `Error: element(s) not found` для «There are no users yet», затем `Locator expected to have count`, `Expected: 0`, `Received: 1`. Обе проверки смотрят на таблицу пользователя с одним другом.
* **B** — `Locator expected to have count`, `Expected: 1`, `Received: 0` и `Inner 'has' locator must belong to the same frame.` Таблица пуста у другого пользователя. Вложенный фильтр с именем друга создан на странице текущего теста, а строки принадлежат другой странице.
* **C** — `TargetClosedError: Target page, context or browser has been closed`. Все три проверки пустой таблицы обращаются к закрытой странице первого теста.
* **Ложный успех** — у обоих пользователей нет друзей. Шаг проверки пустого списка прошёл на чужой странице.
