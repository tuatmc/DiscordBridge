package dev.sugawa.discordbridge.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;

/** 読んだtoml. 末尾のコメントはNight Configが読み捨てるので, configには入らない. */
record TomlDocument(CommentedConfig config, boolean endsWithComment) {}
