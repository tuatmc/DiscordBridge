package dev.sugawa.discordbridge.command;

import java.util.List;
import java.util.Optional;

/** discordbridgeコマンドの処理. */
public interface CommandService {
    /** 実行に要る権限レベル. Configを読む前は3. */
    int requiredLevel();

    /** プレイヤーにbottokenを許さないときに表示する結果. 許すなら空. Configを読む前は許さない. */
    Optional<CommandResult> botTokenRefusalForPlayers();

    /** help で説明できるコマンドの名前. */
    List<String> helpTopics();

    /** message で指定できる種類. */
    List<String> messageTypes();

    /** コマンドの一覧. */
    CommandResult help();

    /** コマンドの使い方. */
    CommandResult help(String topic);

    /** 通知の言語を変える. */
    CommandResult setLanguage(String language);

    /** Botのトークンを変える. 結果にトークンを出さない. */
    CommandResult setBotToken(String token);

    /** Botのトークンを消す. */
    CommandResult removeBotToken();

    /** 通知先のチャンネルを変える. */
    CommandResult setChannel(String channelId);

    /** 通知先のチャンネルを表示する. */
    CommandResult getChannel();

    /** 通知先のチャンネルを消す. */
    CommandResult removeChannel();

    /** Configを読み直す. */
    CommandResult reload();

    /** 通知の有効/無効を表示する. */
    CommandResult getMessage(String type);

    /** 通知の有効/無効を変える. */
    CommandResult setMessage(String type, boolean enabled);
}
