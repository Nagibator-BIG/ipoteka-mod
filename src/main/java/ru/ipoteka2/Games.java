package ru.ipoteka2;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/** Слоты и куриные бега. */
public final class Games {
    private Games() {}

    // ---------- слоты ----------

    private static final String[] SYM = {"Вишня", "Лимон", "Колокол", "Долг", "СЕМЁРКА"};

    private static int roll(ServerPlayer p) {
        int r = p.getRandom().nextInt(100);
        if (r < 30) return 0;
        if (r < 55) return 1;
        if (r < 75) return 2;
        if (r < 90) return 3;
        return 4;
    }

    public static void slots(ServerPlayer p, int bet) {
        if (Bank.count(p) < bet) {
            Bank.msg(p, "Автомат: не хватает слитков.", ChatFormatting.RED);
            return;
        }
        Bank.take(p, bet);
        int a = roll(p), b = roll(p), c = roll(p);
        String line = "[ " + SYM[a] + " | " + SYM[b] + " | " + SYM[c] + " ]";
        int win = 0;
        if (a == b && b == c) {
            int[] mult = {5, 8, 12, 0, 50};
            win = bet * mult[a];
        } else if ((a == b && a != 3) || (a == c && a != 3) || (b == c && b != 3)) {
            win = bet; // пара - возврат ставки
        }
        if (win > 0) {
            Bank.give(p, win);
            Bank.sound(p, win > bet ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP);
            Bank.msg(p, line + (win > bet ? "  ДЖЕКПОТ! +" + (win - bet) : "  Возврат ставки"),
                    win > bet ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.YELLOW);
        } else {
            Bank.sound(p, SoundEvents.VILLAGER_NO);
            Bank.msg(p, line + "  Проигрыш -" + bet + ". Казино всегда в плюсе.", ChatFormatting.RED);
        }
    }

    // ---------- бега ----------

    public static final String[] CHICKENS = {"Рыжая Зинка", "Белый Эдуард", "Чёрная Молния", "Пёстрая Тётя Валя"};

    private static final class Race {
        int pick;
        int bet;
        final double[] prog = new double[4];
    }

    private static final Map<UUID, Race> RACES = new HashMap<>();

    public static void bet(ServerPlayer p, int pick, int bet) {
        if (RACES.containsKey(p.getUUID())) {
            Bank.msg(p, "Бега уже идут!", ChatFormatting.RED);
            return;
        }
        if (Bank.count(p) < bet) {
            Bank.msg(p, "Букмекер: не хватает слитков.", ChatFormatting.RED);
            return;
        }
        Bank.take(p, bet);
        Race r = new Race();
        r.pick = pick - 1;
        r.bet = bet;
        RACES.put(p.getUUID(), r);
        Bank.msg(p, "Ставка " + bet + " на «" + CHICKENS[r.pick] + "». Забег начался!", ChatFormatting.YELLOW);
    }

    /** Вызывается каждые 10 тиков. */
    public static void raceTick(ServerPlayer p) {
        Race r = RACES.get(p.getUUID());
        if (r == null) return;
        int winner = -1;
        double best = 0;
        for (int i = 0; i < 4; i++) {
            if (p.getRandom().nextInt(100) < 10) continue; // курица задремала
            r.prog[i] += 2.5 + p.getRandom().nextDouble() * 5.0;
            if (r.prog[i] >= 100 && r.prog[i] > best) {
                best = r.prog[i];
                winner = i;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            int filled = (int) Math.min(10, r.prog[i] / 10);
            sb.append(i + 1).append(": ").append("=".repeat(filled)).append(">").append("  ");
        }
        p.displayClientMessage(Component.literal(sb.toString()).withStyle(ChatFormatting.GOLD), true);
        if (winner >= 0) {
            RACES.remove(p.getUUID());
            if (winner == r.pick) {
                int win = r.bet * 3;
                Bank.give(p, win);
                Bank.sound(p, SoundEvents.PLAYER_LEVELUP);
                Bank.msg(p, "Победила «" + CHICKENS[winner] + "»! Твой выигрыш: " + win, ChatFormatting.GREEN);
            } else {
                Bank.msg(p, "Победила «" + CHICKENS[winner] + "». Твоя курица проиграла, -" + r.bet,
                        ChatFormatting.RED);
            }
        }
    }

    public static void forget(ServerPlayer p) {
        RACES.remove(p.getUUID());
    }
}
