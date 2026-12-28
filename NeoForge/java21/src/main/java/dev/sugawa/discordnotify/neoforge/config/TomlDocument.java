package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;

/** A parsed file. Night Config drops a comment at the end, so this remembers whether there was one. */
record TomlDocument(CommentedConfig config, boolean endsWithComment) {}
