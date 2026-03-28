package top.ourisland.entitiesmonitor;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.TypeFilter;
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

            Text text = Text.literal(msg);

            PlayerManager pm = server.getPlayerManager();
            pm.broadcast(text, player -> text, config.overlay);

            LOGGER.info("[{}] {}", MOD_ID, msg);

            lastNotifyTick = tickCounter;
        }

        lastWasOver = over;
    }

    private int countAllEntities(MinecraftServer server) {
        CountingList<Entity> counter = new CountingList<>();
        TypeFilter<Entity, Entity> anyEntity = TypeFilter.instanceOf(Entity.class);

        for (ServerWorld world : server.getWorlds()) {
            world.collectEntitiesByType(anyEntity, e -> true, counter);
        }

        return counter.getCount();
    }
}
