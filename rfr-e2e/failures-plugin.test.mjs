import assert from "node:assert/strict";
import { mkdtemp, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import test from "node:test";
import config from "./allurerc.mjs";
import FailuresPlugin from "./failures-plugin.mjs";

test("only the known deletion failure gets an issue link", async (t) => {
  const output = await mkdtemp(join(tmpdir(), "rfr-report-"));
  t.after(() => rm(output, { recursive: true, force: true }));
  const rule = config.resolutions.rules[0];
  const message = "Состав ленты не соответствует описаниям [Париж!, Петербург!, Нью-Йорк!] (1 failure)\n"
    + "\torg.opentest4j.AssertionFailedError: Locator expected to have count\nExpected: 3\nReceived: 4";
  const other = "Locator expected to have count\nExpected: 5\nReceived: 4";
  assert.match(message, new RegExp(rule.messageRegexp));
  assert.doesNotMatch(other, new RegExp(rule.messageRegexp));

  const plugin = new FailuresPlugin({ ...config.plugins.failures.options, results: output });
  await plugin.done({ output }, {
    allTestResults: async () => [
      { id: "after", name: "reload", status: "failed", error: { message }, resolution: "issue" },
      { id: "before", name: "precondition", status: "failed", error: { message: other } },
    ],
    resolutionIssueByTestResultId: async (id) => id === "after" ? rule.issue : undefined,
    retriesByTr: async () => [],
  });
  const report = await readFile(join(output, "failures.md"), "utf8");
  const [fresh, known] = report.split("## Известные проблемы — 1");
  assert.match(fresh, /^# Новые падения: 1 из 2/);
  assert.match(fresh, /precondition/);
  assert.doesNotMatch(fresh, /reload/);
  assert.ok(known.includes("[#11](https://github.com/menand/rfr/issues/11)"));
  assert.match(known, /reload/);
});
