import contextlib
import io
import runpy
from pathlib import Path


check_command = runpy.run_path(Path(__file__).with_name("codex-hooks.py"))["check_command"]
blocked = [
    "git push",
    "git -C 'another directory' push",
    "git -c color.ui=never push",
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
    "pwd && git -C . push",
]
permitted = [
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
