package dev.sugawa.discordbridge.discord.rest;

/** Discordに送るメッセージ. jsonはDiscordのAPIの形式. */
public record OutgoingMessage(DiscordTarget target, String json) {}
