package dev.sugawa.discordbridge.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;

/** 読んだtoml. Night Configは末尾のコメントを捨てるので, あったかを覚える. */
record TomlDocument(CommentedConfig config, boolean endsWithComment) {}
