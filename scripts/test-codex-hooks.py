import contextlib
import io
import json
import runpy
import subprocess
import sys
from pathlib import Path


hook = Path(__file__).with_name("codex-hooks.py")
check_command = runpy.run_path(hook)["check_command"]
blocked = [
    "git -C . rm file",
    "git -c color.ui=never clean -n",
    "git rm file",
    "git clean -n",
    "rm file",
    "/bin/rm file",
    "command rm file",
    "rmdir folder",
    "unlink file",
    "find . -delete",
    "find . -exec rm {} \\;",
    "xargs rm",
]
permitted = [
    "git push",
    "git -C 'another directory' push",
    "git -c color.ui=never push",
    "pwd && git -C . push",
    "mv file .file.20261212.bak",
    "git -C . status",
    "find . -name 'rm'",
    "printf '%s' 'git push'",
]
with contextlib.redirect_stderr(io.StringIO()):
    for command in blocked:
        assert check_command(command) == 2, command
    for command in permitted:
        assert check_command(command) == 0, command


for event_name in ("PreToolUse", "PostToolUse"):
    for fields, diagnostic in [
        ({}, "tool_input"),
        ({"tool_input": None}, "tool_input"),
        ({"tool_input": {}}, "отсутствует поле tool_input.command"),
        ({"tool_input": {"command": None}}, "tool_input.command должно быть строкой"),
        ({"tool_input": {"command": ["git", "push"]}}, "tool_input.command должно быть строкой"),
    ]:
        event = {"hook_event_name": event_name, "cwd": str(Path.cwd()), **fields}
        result = subprocess.run(
            [sys.executable, str(hook)], input=json.dumps(event), capture_output=True, text=True
        )
        assert result.returncode == 2, (event, result.stderr)
        assert diagnostic in result.stderr and "Traceback" not in result.stderr, result.stderr
