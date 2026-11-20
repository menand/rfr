# allure-gradle: allureServe открывает старый отчёт

Черновик задачи для `allure-framework/allure-gradle` по форме `bug_report.yml`. Задача ещё не создана. Похожих задач и PR нет на 2026-11-20; близкие, но другие — #217 и #172. Обход в `rfr-e2e/build.gradle`: `doFirst` задачи `allureServe` удаляет её каталог отчёта; убрать после выхода версии плагина с исправлением.

---

**Title:** allureServe with Allure 3 serves the previous report when its report directory is not empty

### Before submitting

- [x] I searched the existing issues and docs for a similar problem.
- [x] This issue is about `allure-gradle`, not another Allure integration.

### Current behavior

`AllureServe.execAllure3()` runs `allure generate <results> --output build/reports/allure-report/allureServe` without cleaning the directory first. When the directory already holds a report from a previous run, Allure 3 writes the new `awesome` report into the `awesome/` subdirectory, and `allure open build/reports/allure-report/allureServe` then serves the stale report from the directory root. The new report is reachable only at `/awesome/`.

### Steps to reproduce

1. Apply `io.qameta.allure` with `allure.version = '3.17.0'` and run the tests so that all of them pass.
2. Run `./gradlew allureServe` and stop it.
3. Make a test fail and run the tests again.
4. Run `./gradlew allureServe` again: the report still shows all tests passed, while `build/reports/allure-report/allureServe/awesome/summary.json` contains the failure.

### Expected behavior

`allureServe` serves the report built from the current results, as `allureReport` does with `clean = true`.

### Relevant Gradle configuration

```groovy
plugins {
    id 'io.qameta.allure' version '4.3.0'
}

allure {
    version = '3.17.0'
    adapter {
        autoconfigure.set(false)
    }
    report {
        configFile = file('allurerc.mjs')
    }
}

tasks.named('allureServe') {
    doFirst {
        allure3ReportDir.get().asFile.deleteDir()
    }
}
```

The last block is the workaround.

### Versions

- allure-gradle: 4.3.0; `AllureServe.kt` is unchanged in 4.3.1 and `main`
- Allure: 3.17.0
- Gradle: 9.7.1
- Java: 25
- OS: macOS

### Proposed fix

Delete `allure3ReportDir` in `AllureServe.execAllure3()` before `generate`, as `AllureReport.exec()` does when `clean` is set. The directory belongs to the task and is regenerated on every run, so no option is needed. A regression test in `AllureServeIntegrationTest` puts a stale file into `build/reports/allure-report/allureServe`, runs `allureServe` with the fake `allure` executable and asserts that the file is gone.
