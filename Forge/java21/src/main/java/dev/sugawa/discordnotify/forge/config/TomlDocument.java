package dev.sugawa.discordnotify.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;

/** A parsed file. Night Config drops a comment at the end, so the config does not have it. */
record TomlDocument(CommentedConfig config, boolean endsWithComment) {}
