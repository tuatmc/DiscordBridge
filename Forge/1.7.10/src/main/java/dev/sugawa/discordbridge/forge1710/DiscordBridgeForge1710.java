package dev.sugawa.discordbridge.forge1710;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.sugawa.discordbridge.BridgeService;
import dev.sugawa.discordbridge.DiscordBridge;
import dev.sugawa.discordbridge.config.file.TomlConfigProvider;
import dev.sugawa.discordbridge.notification.PlayerInfo;
import java.nio.file.Path;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AchievementEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Java 21以降のGTNH向けForge 1.7.10アダプター. クライアントでは起動しない. */
@Mod(
        modid = "discordbridge",
        name = "DiscordBridge",
        useMetadata = true,
        acceptedMinecraftVersions = "[1.7.10]",
        acceptableRemoteVersions = "*")
public final class DiscordBridgeForge1710 {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private final ServerTasks tasks = new ServerTasks();
    private final AchievementNotifications achievements = new AchievementNotifications(tasks);
    private DiscordBridge bridge;
    private MinecraftServer server;

    /** 専用サーバーだけでcoreとイベント購読を用意する. */
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (!event.getSide().isServer()) {
            return;
        }
        Path configuration = event.getModConfigurationDirectory().toPath().toAbsolutePath();
        bridge = new BridgeService(
                new TomlConfigProvider(configuration), new LegacyModTranslations(configuration.getParent()));
        FMLCommonHandler.instance().bus().register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** 設定の読込後にコマンドを登録する. */
    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        if (bridge == null) {
            return;
        }
        server = event.getServer();
        tasks.start();
        safely("start", () -> bridge.start(new LegacyServerAccess(server, tasks)));
        safely(
                "register the commands",
                () -> event.registerServerCommand(new LegacyCommand(server, bridge.commands(), tasks)));
    }

    /** 世界の起動が完了した後に連携を開始する. */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        if (bridge != null) {
            safely("handle the server start", bridge::serverStarted);
        }
    }

    /** 通常の停止で連携を閉じる. */
    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        stop();
    }

    /** 通常の停止イベントが来なかった場合にも連携を閉じる. */
    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        stop();
        server = null;
    }

    private void stop() {
        tasks.stop();
        achievements.clear();
        if (bridge != null) {
            safely("stop", bridge::stop);
        }
    }

    /** 受信スレッドの処理をサーバーtickで実行する. */
    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            safely("deliver received chat", tasks::tick);
        }
    }

    /** 実プレイヤーの参加を渡す. */
    @SubscribeEvent
    public void playerJoined(PlayerEvent.PlayerLoggedInEvent event) {
        if (isRealServerPlayer(event.player)) {
            safely("handle a player join", () -> bridge.playerJoined(playerInfo((EntityPlayerMP) event.player)));
        }
    }

    /** 実プレイヤーの退出を渡す. */
    @SubscribeEvent
    public void playerLeft(PlayerEvent.PlayerLoggedOutEvent event) {
        if (isRealServerPlayer(event.player)) {
            safely("handle a player leave", () -> bridge.playerLeft(playerInfo((EntityPlayerMP) event.player)));
        }
    }

    /** 取り消されなかったチャット本文を渡す. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public void chat(ServerChatEvent event) {
        if (isOnlineRealPlayer(event.player)) {
            safely("handle a chat message", () -> bridge.playerChatted(playerInfo(event.player), chatBody(event)));
        }
    }

    /** AchievementEventは付与前なので, 既得・前提未達のものはhelperで除外する. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public void achievement(AchievementEvent event) {
        if (event.entityPlayer instanceof EntityPlayerMP player
                && isOnlineRealPlayer(player)
                && server.func_147136_ar()) {
            safely("handle an achievement", () -> {
                String title = LegacyAchievements.titleIfNew(player, event.achievement, bridge.translations());
                if (title != null) {
                    String key = player.getUniqueID() + ":" + event.achievement.statId;
                    achievements.defer(
                            key,
                            () -> isOnlineRealPlayer(player)
                                    && server.func_147136_ar()
                                    && player.func_147099_x().hasAchievementUnlocked(event.achievement),
                            () -> bridge.advancementEarned(playerInfo(player), title));
                }
            });
        }
    }

    /** CombatTrackerが消える前に実プレイヤーの死亡を渡す. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public void death(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP player && isOnlineRealPlayer(player)) {
            safely(
                    "handle a player death",
                    () -> bridge.playerDied(
                            playerInfo(player), render(player.func_110142_aN().func_151521_b())));
        }
    }

    private boolean isRealServerPlayer(EntityPlayer player) {
        return bridge != null
                && server != null
                && player instanceof EntityPlayerMP
                && !(player instanceof FakePlayer)
                && !player.worldObj.isRemote;
    }

    private boolean isOnlineRealPlayer(EntityPlayerMP player) {
        return isRealServerPlayer(player)
                && server.getConfigurationManager().playerEntityList.contains(player);
    }

    private PlayerInfo playerInfo(EntityPlayerMP player) {
        return new PlayerInfo(player.getGameProfile().getName(), render(player.func_145748_c_()));
    }

    private String chatBody(ServerChatEvent event) {
        if (event.component == null) {
            return event.message;
        }
        if (event.component.getKey().equals("chat.type.text") && event.component.getFormatArgs().length == 2) {
            Object body = event.component.getFormatArgs()[1];
            return body instanceof IChatComponent component ? render(component) : String.valueOf(body);
        }
        return render(event.component);
    }

    private String render(IChatComponent component) {
        return LegacyComponentText.render(component, bridge.translations());
    }

    private static void safely(String action, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException | LinkageError failure) {
            LOGGER.error("Failed to " + action, SafeFailure.withoutMessages(failure));
        }
    }
}
