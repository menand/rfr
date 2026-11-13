import { fileURLToPath } from "node:url";

export default {
  output: fileURLToPath(new URL("build/reports/allure-report/allureReport", import.meta.url)),
  plugins: {
    awesome: {
      options: {
        singleFile: false,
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
  ],
};
