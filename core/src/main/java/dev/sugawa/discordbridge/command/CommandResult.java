package dev.sugawa.discordbridge.command;

import java.util.List;

/** コマンドの成否と, 実行者に表示する行. */
public record CommandResult(boolean success, List<String> lines) {}
