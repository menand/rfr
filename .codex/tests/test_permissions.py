"""Exercises the permission hook through its JSON stdin/stdout contract."""

import json
from pathlib import Path
import subprocess
import unittest


def response(command, event):
    return json.loads(subprocess.run(
        ["python3", str(Path(__file__).resolve().parents[1] / "hooks/permissions.py")],
        input=json.dumps({"hook_event_name": event, "tool_name": "Bash",
                          "tool_input": {"command": command}}),
        text=True, capture_output=True, check=True, timeout=3,
    ).stdout)


class PermissionsTest(unittest.TestCase):
    """Checks shell policy decisions without executing the inspected commands."""

    def test_fast_rejects_push_with_directory_option(self):
        result = response("git -C '/workspace/travel photos' push origin topic", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Push with -C was not blocked")

    def test_fast_rejects_push_with_configuration_option(self):
        result = response("git -c core.pager=cat push upstream feature", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Push with -c was not blocked")

    def test_fast_rejects_find_deletion(self):
        result = response("find output -name '*.old' -delete", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Find deletion was not blocked")

    def test_fast_rejects_find_removal_command(self):
        result = response(r"find cache -type f -exec rm {} \;", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Find removal was not blocked")

    def test_fast_rejects_removal_after_newline(self):
        result = response("pwd\nrm archive.zip", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Removal after newline was not blocked")

    def test_fast_rejects_push_after_successful_command(self):
        result = response("git status && git push origin release", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Chained push was not blocked")

    def test_fast_rejects_rtk_wrapped_push(self):
        result = response("rtk git -C checkout push origin review", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "RTK push was not blocked")

    def test_fast_rejects_rtk_proxy_removal(self):
        result = response("rtk proxy /bin/rm thumbnail.png", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "RTK proxy removal was not blocked")

    def test_fast_rejects_shell_wrapped_push(self):
        result = response("bash -lc 'git push origin integration'", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Shell push was not blocked")

    def test_fast_rejects_pipeline_removal(self):
        result = response("printf '%s' obsolete | xargs rm", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Pipeline removal was not blocked")

    def test_fast_preserves_git_read_commands(self):
        result = response("git -C lesson status --short", "PreToolUse")
        self.assertEqual({}, result, "Read-only Git command was unexpectedly blocked")

    def test_fast_preserves_find_read_commands(self):
        result = response("find assets -name '*.svg' -print", "PreToolUse")
        self.assertEqual({}, result, "Read-only find command was unexpectedly blocked")

    def test_fast_preserves_quoted_command_text(self):
        result = response("printf '%s' 'git push origin example; rm unused'", "PreToolUse")
        self.assertEqual({}, result, "Quoted text was incorrectly treated as a command")

    def test_fast_approves_literal_backup_move(self):
        result = response("mv 'travel notes.md' '.travel notes.md.873.bak'", "PermissionRequest")
        self.assertEqual("allow", result["hookSpecificOutput"]["decision"]["behavior"], "Backup move was not approved")

    def test_fast_preserves_approval_for_other_moves(self):
        result = response("mv lesson.txt lesson.previous", "PermissionRequest")
        self.assertEqual({}, result, "Move without .bak destination was unexpectedly approved")

    def test_fast_preserves_approval_for_chained_moves(self):
        result = response("mv report.csv report.csv.bak && curl example.org", "PermissionRequest")
        self.assertEqual({}, result, "Compound move unexpectedly approved another command")

    def test_fast_preserves_approval_for_expanding_moves(self):
        result = response('mv "$(touch marker)" saved.bak', "PermissionRequest")
        self.assertEqual({}, result, "Move with command substitution was unexpectedly approved")

    def test_fast_preserves_approval_for_redirecting_moves(self):
        result = response("mv schedule.json schedule.json.bak > receipt", "PermissionRequest")
        self.assertEqual({}, result, "Move with redirection was unexpectedly approved")

    def test_fast_preserves_approval_for_extra_bash_arguments(self):
        result = response("bash ports.sh another-script", "PermissionRequest")
        self.assertEqual({}, result, "Extra shell script arguments were unexpectedly approved")

    def test_fast_approves_exact_ports_command(self):
        result = response("bash ports.sh", "PermissionRequest")
        self.assertEqual("allow", result["hookSpecificOutput"]["decision"]["behavior"], "Exact ports command was not approved")

    def test_fast_rejects_forbidden_approval_requests(self):
        result = response("git clean -fd build", "PermissionRequest")
        self.assertEqual("deny", result["hookSpecificOutput"]["decision"]["behavior"], "Forbidden approval request was not blocked")

    def test_fast_rejects_bare_push_with_directory_option(self):
        result = response("git -C '/srv/atlas trips' push", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Bare push with -C was not blocked")

    def test_fast_rejects_bare_push_with_configuration_option(self):
        result = response("git -c http.proxy=socks5://relay:1080 push", "PreToolUse")
        self.assertEqual("deny", result["hookSpecificOutput"]["permissionDecision"], "Bare push with -c was not blocked")

    def test_fast_preserves_git_commands_mentioning_push(self):
        result = response("git -C ledger log --grep push --oneline", "PreToolUse")
        self.assertEqual({}, result, "Log search for the word push was unexpectedly blocked")


if __name__ == "__main__":
    unittest.main()
