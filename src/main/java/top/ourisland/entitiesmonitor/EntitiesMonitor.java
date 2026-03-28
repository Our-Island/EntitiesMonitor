package top.ourisland.entitiesmonitor;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;
import org.slf4j.Logger;

import java.nio.file.Path;

public class EntitiesMonitor implements ModInitializer {

    public static final String MOD_ID = "entitiesmonitor";
    private static final Logger LOGGER = LogUtils.getLogger();

    private EntitiesMonitorConfig config;

    private long tickCounter = 0;
    private long lastNotifyTick = -1;
    private boolean lastWasOver = false;

    @Override
    public void onInitialize() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json");
        this.config = EntitiesMonitorConfig.loadOrCreate(configPath);

        LOGGER.info("[{}] Loaded config: threshold={}, checkIntervalTicks={}, cooldownTicks={}",
                MOD_ID, config.threshold, config.checkIntervalTicks, config.cooldownTicks);

        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
    }

    private void onServerTick(MinecraftServer server) {
        tickCounter++;

        if (config.checkIntervalTicks <= 0) return;
        if (tickCounter % config.checkIntervalTicks != 0) return;

        int total = countAllEntities(server);
        boolean over = total > config.threshold;

        boolean cooldownReady = (lastNotifyTick < 0) || (tickCounter - lastNotifyTick >= config.cooldownTicks);
        boolean shouldNotify = (over && !lastWasOver) || (over && cooldownReady);

        if (shouldNotify) {
            String msg = config.messageTemplate
                    .replace("{count}", String.valueOf(total))
                    .replace("{threshold}", String.valueOf(config.threshold));

            Component text = Component.literal(msg);

            PlayerList pl = server.getPlayerList();
            pl.broadcastSystemMessage(text, _ -> text, config.overlay);

            LOGGER.info("[{}] {}", MOD_ID, msg);

            lastNotifyTick = tickCounter;
        }

        lastWasOver = over;
    }

    private int countAllEntities(MinecraftServer server) {
        CountingList<Entity> counter = new CountingList<>();
        EntityTypeTest<Entity, Entity> anyEntity = EntityTypeTest.forClass(Entity.class);

        for (ServerLevel world : server.getAllLevels()) {
            world.getEntities(anyEntity, _ -> true, counter);
        }

        return counter.getCount();
    }

}
