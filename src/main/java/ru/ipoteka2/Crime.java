package ru.ipoteka2;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;

/** Преступления, полиция, уборка временных мобов. */
public final class Crime {
    private Crime() {}

    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    public static void assault(ServerPlayer p) {
        long now = p.serverLevel().getGameTime();
        Long last = COOLDOWN.get(p.getUUID());
        if (last != null && now - last < 200) return;
        COOLDOWN.put(p.getUUID(), now);

        int fine = Math.min(6, Bank.count(p));
        Bank.take(p, fine);
        Bank.msg(p, "Ты ударил жителя! Свидетели вызвали полицию. Штраф: " + fine, ChatFormatting.RED);

        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 2; i++) {
            IronGolem g = EntityType.IRON_GOLEM.create(level);
            if (g == null) continue;
            double ang = p.getRandom().nextDouble() * Math.PI * 2;
            g.moveTo(p.getX() + Math.cos(ang) * 5, p.getY(), p.getZ() + Math.sin(ang) * 5, 0, 0);
            g.setCustomName(Component.literal("Полицейский").withStyle(ChatFormatting.BLUE));
            g.setCustomNameVisible(true);
            g.addTag("ipoteka_temp");
            g.setTarget(p);
            level.addFreshEntity(g);
        }
    }

    /** Раз в 10 секунд убираем коллекторов и полицейских, которые уже давно живут. */
    public static void cleanup(ServerPlayer p) {
        List<Mob> list = p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(96.0),
                m -> m.getTags().contains("ipoteka_temp") && m.tickCount > 3600);
        for (Mob m : list) {
            m.discard();
        }
    }
}
