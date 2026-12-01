"""Adapts the imported Claude shell policy to Codex hook events."""

import fnmatch
import itertools
import json
from pathlib import Path
import re
import shlex
import sys


def arguments(command):
    lexer = shlex.shlex(command, posix=True, punctuation_chars=";&|()\n")
    lexer.whitespace = " \t\r"
    lexer.whitespace_split = True
    return list(lexer)


def unwrapped(arguments):
    if arguments[:2] == ["rtk", "proxy"]:
        return arguments[2:]
    if arguments[:1] == ["rtk"]:
        return arguments[1:]
    return arguments


def commands(command, depth=0):
    if depth > 8:
        raise ValueError("Shell wrapper nesting exceeds the supported limit")
    for separator, group in itertools.groupby(
        arguments(command), lambda token: bool(token) and all(char in ";&|()\n" for char in token)
    ):
        if separator:
            continue
        tokens = unwrapped(list(group))
        if not tokens:
            continue
        yield tokens
        if Path(tokens[0]).name in {"bash", "sh", "zsh"} and len(tokens) >= 3:
            if tokens[1].startswith("-") and "c" in tokens[1][1:]:
                yield from commands(tokens[2], depth + 1)


def canonical(tokens):
    # Git global options precede the subcommand, so rules compare subcommands without them.
    if tokens[:1] != ["git"]:
        return " ".join(tokens)
    rest = tokens[1:]
    while rest and rest[0].startswith("-"):
        rest = rest[2:] if rest[0] in {
            "-C", "-c", "--git-dir", "--work-tree", "--namespace", "--config-env", "--super-prefix"
        } else rest[1:]
    return " ".join(["git", *rest])


def reason(command, policy):
    for candidate in map(canonical, commands(command)):
        for entry in policy["deny"]:
            pattern = canonical(entry[5:-1].split(" "))
            if fnmatch.fnmatchcase(candidate, pattern) or (
                pattern.endswith(" *") and fnmatch.fnmatchcase(candidate, pattern[:-2])
            ):
                return "Command is forbidden by imported Claude rule: " + entry
    return ""


def approved(command, policy):
    # Shell expansions and compound commands must retain normal approval checks.
    if re.search(r"[\n\r$`<>;&|()*?\[\]{}\\]", command):
        return False
    tokens = unwrapped(arguments(command))
    if "Bash(bash ports.sh)" in policy["allow"] and tokens == ["bash", "ports.sh"]:
        return True
    return (
        "Bash(mv * *.bak)" in policy["allow"]
        and len(tokens) == 3
        and tokens[0] == "mv"
        and bool(tokens[1])
        and not tokens[1].startswith("-")
        and not tokens[2].startswith("-")
        and tokens[2].endswith(".bak")
    )


def decision(event, behavior, message):
    if event == "PermissionRequest":
        return {"hookSpecificOutput": {
            "hookEventName": event,
            "decision": {"behavior": behavior, "message": message},
        }}
    return {"hookSpecificOutput": {
        "hookEventName": "PreToolUse",
        "permissionDecision": behavior,
        "permissionDecisionReason": message,
    }}


def response(payload, policy):
    if payload.get("tool_name") != "Bash":
        return {}
    event = payload["hook_event_name"]
    command = payload["tool_input"]["command"]
    if event not in {"PreToolUse", "PermissionRequest"} or not isinstance(command, str):
        raise ValueError("Unsupported shell hook payload")
    message = reason(command, policy)
    if message:
        return decision(event, "deny", message)
    if event == "PermissionRequest" and approved(command, policy):
        return decision(event, "allow", "Literal command matches imported Claude permission")
    return {}


if __name__ == "__main__":
    try:
        print(json.dumps(response(
            json.load(sys.stdin),
            json.loads((Path(__file__).resolve().parents[1] / "permissions.json").read_text()),
        )))
    except (OSError, ValueError, KeyError, TypeError, RecursionError) as error:
        print("Cannot validate shell command against imported Claude permissions: " + str(error), file=sys.stderr)
        sys.exit(2)
