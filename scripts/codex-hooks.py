import json
import re
import shlex
import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
REMOVAL = {"rm", "rmdir", "unlink"}
COMMAND_SEPARATORS = frozenset(";&|()\n")
JAVA_MODULES = {"rfr-auth", "rfr-api", "rfr-e2e"}
PATCH_PATH = re.compile(r"^\*\*\* (?:(?:Add|Update|Delete) File|Move to): (.+)$", re.MULTILINE)


def executable(word):
    return Path(word).name


def forbidden(words):
    if words and executable(words[0]) == "command":
        words = words[1:]
    if not words:
        return False

    program, *args = words
    program = executable(program)
    if program in REMOVAL:
        return True
    if program == "git":
        while args and args[0] in {"-C", "-c", "--git-dir", "--work-tree"}:
            args = args[2:]
        return bool(args and args[0] in {"push", "rm", "clean"})
    if program == "find":
        return "-delete" in args or any(
            option in {"-exec", "-execdir"} and executable(command) in REMOVAL
            for option, command in zip(args, args[1:])
        )
    return program == "xargs" and bool(args) and executable(args[0]) in REMOVAL


def check_command(command):
    # shortcut: inspects literal shell words, use a managed policy for arbitrary shell code.
    lexer = shlex.shlex(command, posix=True, punctuation_chars=";&|()\n")
    lexer.whitespace = " \t\r"
    lexer.whitespace_split = True
    try:
        tokens = list(lexer)
    except ValueError:
        return 0

    words = []
    for token in [*tokens, ";"]:
        if token and all(char in COMMAND_SEPARATORS for char in token):
            if forbidden(words):
                print("Команда запрещена правилами Rangiffler. Для резервной копии используй mv в файл .bak.", file=sys.stderr)
                return 2
            words.clear()
        else:
            words.append(token)
    return 0


def check_patch(patch, cwd):
    checked_modules = set()
    diagnostics = []
    for name in dict.fromkeys(PATCH_PATH.findall(patch)):
        path = (cwd / name).resolve()
        try:
            relative = path.relative_to(ROOT)
        except ValueError:
            continue
        if relative.parts[0] in JAVA_MODULES and path.suffix == ".java":
            module = relative.parts[0]
            if module in checked_modules:
                continue
            checked_modules.add(module)
        elif not (relative.parts[:2] == ("rfr-gql-client", "src") and path.suffix in {".ts", ".tsx"} and path.is_file()):
            continue

        result = subprocess.run(
            ["bash", str(ROOT / ".claude/hooks/compile.sh")],
            cwd=ROOT,
            input=json.dumps({"tool_input": {"file_path": str(path)}}),
            capture_output=True,
            text=True,
        )
        if result.returncode:
            diagnostics.append(result.stderr or result.stdout)
    if diagnostics:
        print("".join(diagnostics), file=sys.stderr, end="")
        return 2
    return 0


if __name__ == "__main__":
    event = json.load(sys.stdin)
    tool_input = event.get("tool_input", {})
    if not isinstance(tool_input, dict):
        print("Поле tool_input должно быть объектом.", file=sys.stderr)
        sys.exit(2)
    if "command" not in tool_input:
        print("В событии отсутствует поле tool_input.command.", file=sys.stderr)
        sys.exit(2)
    command = tool_input.get("command")
    if not isinstance(command, str):
        print("Поле tool_input.command должно быть строкой.", file=sys.stderr)
        sys.exit(2)

    if event["hook_event_name"] == "PreToolUse":
        sys.exit(check_command(command))
    sys.exit(check_patch(command, Path(event["cwd"])))
