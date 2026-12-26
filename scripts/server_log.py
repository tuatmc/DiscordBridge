"""終了したサーバーのコンソールの出力に, DiscordBridgeのエラーが無いことを確かめる."""

import re
from typing import NamedTuple

from server_process import CheckFailed

# Fabricのサーバーの既定の形にはロガーの名前が無いので, ForgeとNeoForgeのコンソールの形にそろえる
FABRIC_CONFIG = """<Configuration shutdownHook="disable">
  <Appenders>
    <Console name="Console">
      <PatternLayout pattern="[%d{HH:mm:ss}] [%t/%level] [%c{2.}/%markerSimpleName]: %msg{nolookups}%n%ex"/>
    </Console>
  </Appenders>
  <Loggers>
    <Root level="info"><AppenderRef ref="Console"/></Root>
  </Loggers>
</Configuration>
"""
COLOR = re.compile(r"\x1b\[[\d;]*m")
ENTRY = re.compile(
    r"^\[[\d:.]+\] \[.*?/(?P<level>[A-Z]+)\] \[(?P<logger>[^/\]\n]*)(?:/[^\]\n]*)?\]: |^Exception in thread ",
    re.MULTILINE,
)
MOD_LOGGER = re.compile(r"DiscordBridge|de\.su\.di\..+")
MOD_IN_TEXT = re.compile(r"\bdev\.sugawa\.discordbridge\.|\bdiscordbridge\.mixins\.json\b|\bthread \"DiscordBridge-")
SHOWN_ERRORS = 5
SHOWN_LINES = 2


class Entry(NamedTuple):
    """ログの1件. textは例外のスタックトレースも含む. 捕まえていない例外にはlevelとloggerが無い."""

    line: int
    level: str | None
    logger: str | None
    text: str

    def is_from_mod(self):
        return self.logger is not None and MOD_LOGGER.fullmatch(self.logger) is not None

    def is_mod_error(self):
        """ローダーやMinecraftの名前で出た, DiscordBridgeが原因のものも含む."""
        return self.level in ("ERROR", "FATAL", None) and (self.is_from_mod() or MOD_IN_TEXT.search(self.text) is not None)

    def summary(self):
        return "\n".join(f"  {self.line + i}: {line}" for i, line in enumerate(self.text.splitlines()[:SHOWN_LINES]))


def read_entries(log):
    output = COLOR.sub("", log.read_text(encoding="utf-8", errors="replace"))
    matches = list(ENTRY.finditer(output))
    ends = [match.start() for match in matches[1:]] + [len(output)]
    return [
        Entry(output.count("\n", 0, match.start()) + 1, match["level"], match["logger"], output[match.start() : end])
        for match, end in zip(matches, ends)
    ]


def check_log(log, expected_warning):
    """必ず出る警告を見分けられないときも失敗にする. 例外の出力が警告に割り込むことがあるので, エラーを先に見る."""
    entries = read_entries(log)
    errors = [entry for entry in entries if entry.is_mod_error()]
    if errors:
        shown = "\n".join(entry.summary() for entry in errors[:SHOWN_ERRORS])
        raise CheckFailed(f"{log.name} にDiscordBridgeのエラーが{len(errors)}件ある\n{shown}")
    if not any(e.is_from_mod() and e.level == "WARN" and expected_warning in e.text for e in entries):
        raise CheckFailed(
            f"{log.name} でDiscordBridgeの警告「{expected_warning}」を見分けられない. "
            "ログの形が変わったなら server_log.py の ENTRY と MOD_LOGGER を, "
            "Modの警告が変わったなら server_check.py の NOT_CONNECTED を直す"
        )
