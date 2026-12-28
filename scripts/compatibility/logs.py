"""Finds in the logs of a server what the mod did wrong, and what is a known error of others."""

import re

ENTRY = re.compile(r"^(?=\[[^\]\n]+\] \[[^\n]*?/(?:TRACE|DEBUG|INFO|WARN|ERROR|FATAL)\])", re.MULTILINE)
PROBLEM = re.compile(r"\A\[[^\]\n]+\] \[[^\n]*?/(WARN|ERROR|FATAL)\]")
STACK_FRAME = re.compile(r"^[ \t]+at |^Exception in thread ", re.MULTILINE)
# Forge and NeoForge shorten the package. The loaders warn when they complete a config file
MOD_NAME = re.compile(r"discordnotify(?!-server\.toml)|dev\.sugawa|de\.su\.di\.", re.IGNORECASE)
MOD_FRAME = "dev.sugawa.discordnotify"
# NeoForge 26.4 drops a client without a loader at random, also without the mod
VANILLA_FILTER_ERROR = re.compile(
    r"IllegalArgumentException: Duplicate handler name: neoforge:vanilla_filter"
    r"|NoSuchElementException.*(neoforge:vanilla_filter|VanillaConnectionNetworkFilter)")


def entries(log):
    """Split a log into its entries, each with its stack trace."""
    return ENTRY.split(log)


def mod_problems(log, expected):
    """Return the warnings, errors and stack traces that name the mod, without the expected warnings."""
    return [entry.strip() for entry in entries(log) if _is_mod_problem(entry) and not re.search(expected, entry)]


def _is_mod_problem(entry):
    return MOD_NAME.search(entry) and (PROBLEM.match(entry) or STACK_FRAME.search(entry))


def is_dropped_by_neoforge(log):
    """Does the log show the known error, without the mod in its stack trace?"""
    errors = [entry for entry in entries(log) if VANILLA_FILTER_ERROR.search(entry)]
    return bool(errors) and not any(MOD_FRAME in error for error in errors)


def threads_of_mod(dump):
    """Return the threads of a Java thread dump that keep Java alive and run code of the mod."""
    threads = re.split(r'\n(?=")', dump)
    return [thread.strip() for thread in threads
            if thread.startswith('"') and MOD_FRAME in thread and " daemon " not in thread.split("\n", 1)[0]]
