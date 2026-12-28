package dev.sugawa.discordnotify.discord.rest;

/** Discordに送るメッセージ. jsonはDiscordのAPIの形式. */
public record OutgoingMessage(DiscordTarget target, String json) {}
