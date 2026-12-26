import { fileURLToPath } from "node:url";

const links = {
  github: { nameTemplate: "#%s", urlTemplate: "https://github.com/menand/rfr/issues/%s" },
};

export default {
  output: fileURLToPath(new URL("build/reports/allure-report/allureReport", import.meta.url)),
  resolutions: {
    links,
    knownIssuesPath: fileURLToPath(new URL("build/known-issues.json", import.meta.url)),
    rules: [{
      resolution: "issue",
      issue: { type: "github", id: "11" },
      testCaseId: ["8a957b40004532ce02b987ed7b404038"],
      messageRegexp: /^Состав ленты [^\n]+\(1 failure\)\s+[^\n]+Locator expected to have count\s+Expected: 3\s+Received: 4\b/.source,
    }],
  },
  plugins: {
    awesome: {
      options: {
        singleFile: false,
      },
    },
    failures: {
      import: fileURLToPath(new URL("failures-plugin.mjs", import.meta.url)),
      options: {
        results: fileURLToPath(new URL("build/allure-results", import.meta.url)),
        links,
      },
    },
  },
  categories: [
    {
      name: "visual",
      matchers: {
        statuses: ["failed"],
        trace: /io\.student\.rangiffler\.visual\.ScreenshotMismatchError/,
      },
    },
    {
      name: "stand",
      matchers: {
        statuses: ["failed", "broken"],
        trace: /net::ERR_|ECONNREFUSED|Connection refused|CommunicationsException|CannotGetJdbcConnectionException/,
      },
    },
    {
      name: "data",
      matchers: {
        statuses: ["broken"],
        trace: /BadSqlGrammarException|SQLSyntaxErrorException|DataIntegrityViolationException/,
      },
    },
  ],
};
