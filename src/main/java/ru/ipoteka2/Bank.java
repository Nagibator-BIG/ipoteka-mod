package ru.ipoteka2;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Деньги, ипотека, МФО, ежедневные платежи. Валюта - золотые слитки. */
public final class Bank {
    private Bank() {}

    public static final String KEY = "ipoteka_navsegda";
    public static final long DAY = 24000L;

    public static final String[] NAMES = {"Студия в Ипотечнинске", "Однушка у метро", "Пентхаус «Навсегда»"};
    public static final int[] LOAN = {24, 64, 192};
    public static final int[] RATE = {20, 25, 35};
    public static final int[] TERM = {8, 10, 14};

    public static final int MICRO_GET = 8;
    public static final int MICRO_OWE = 16;
    public static final int MICRO_DAYS = 3;

    public static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY)) {
            root.put(KEY, new CompoundTag());
        }
        return root.getCompound(KEY);
    }

    public static boolean hasLoan(CompoundTag d) {
        return d.getInt("tier") > 0 && d.getInt("debt") > 0;
    }

    public static void msg(ServerPlayer p, String text, ChatFormatting color) {
        p.sendSystemMessage(Component.literal("[ДолгоБанк] " + text).withStyle(color));
    }

    public static void sound(ServerPlayer p, SoundEvent ev) {
        p.playNotifySound(ev, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void title(ServerPlayer p, String text, ChatFormatting color) {
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(text).withStyle(color)));
    }

    public static int rating(CompoundTag d) {
        return d.contains("rating") ? d.getInt("rating") : 100;
    }

    public static void addRating(CompoundTag d, int delta) {
        d.putInt("rating", Math.max(0, Math.min(100, rating(d) + delta)));
    }

    public static void newKey(ServerPlayer p) {
        CompoundTag d = data(p);
        if (d.getInt("apt") <= 0) {
            msg(p, "У тебя нет квартиры - ключ не нужен.", ChatFormatting.RED);
            return;
        }
        if (count(p) < 1) {
            msg(p, "Дубликат ключа стоит 1 слиток.", ChatFormatting.RED);
            return;
        }
        take(p, 1);
        giveStack(p, new ItemStack(ModItems.KEY.get()));
        msg(p, "Выдан дубликат ключа (-1 слиток).", ChatFormatting.GREEN);
    }

    // ---------- деньги в инвентаре ----------

    public static int count(ServerPlayer p) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) {
            if (s.is(Items.GOLD_INGOT)) n += s.getCount();
        }
        for (ItemStack s : p.getInventory().offhand) {
            if (s.is(Items.GOLD_INGOT)) n += s.getCount();
        }
        return n;
    }

    public static void take(ServerPlayer p, int amount) {
        int left = amount;
        for (ItemStack s : p.getInventory().items) {
            if (left <= 0) return;
            if (s.is(Items.GOLD_INGOT)) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
        for (ItemStack s : p.getInventory().offhand) {
            if (left <= 0) return;
            if (s.is(Items.GOLD_INGOT)) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
    }

    public static void give(ServerPlayer p, int amount) {
        int left = amount;
        while (left > 0) {
            int t = Math.min(64, left);
            giveStack(p, new ItemStack(Items.GOLD_INGOT, t));
            left -= t;
        }
    }

    public static void giveStack(ServerPlayer p, ItemStack st) {
        if (!p.getInventory().add(st)) {
            p.drop(st, false);
        }
    }

    // ---------- ипотека ----------

    public static void menu(ServerPlayer p) {
        Menu.bank(p);
    }

    public static int total(int tier) {
        return (int) Math.ceil(LOAN[tier] * (1.0 + RATE[tier] / 100.0));
    }

    public static int daily(int tier) {
        return (int) Math.ceil(total(tier) / (double) TERM[tier]);
    }

    public static void takeLoan(ServerPlayer p, int tierNum) {
        CompoundTag d = data(p);
        if (hasLoan(d)) {
            msg(p, "У тебя уже есть ипотека. Сначала выплати её!", ChatFormatting.RED);
            return;
        }
        int r = rating(d);
        if (r < 30 || (r < 60 && tierNum > 1)) {
            msg(p, "Банк отказал: кредитный рейтинг " + r + "/100 слишком низкий"
                    + (r >= 30 ? " (доступна только студия)." : ". Погаси долги и подожди."), ChatFormatting.RED);
            sound(p, SoundEvents.VILLAGER_NO);
            return;
        }
        int t = tierNum - 1;
        d.putInt("tier", tierNum);
        d.putInt("debt", total(t));
        d.putInt("daily", daily(t));
        d.putInt("daysLeft", TERM[t]);
        d.putInt("missed", 0);
        d.putLong("lastDay", p.serverLevel().getDayTime() / DAY);
        give(p, LOAN[t]);
        Apartment.build(p, tierNum);
        d.putInt("apt", tierNum);
        giveStack(p, new ItemStack(ModItems.KEY.get()));
        msg(p, "Ипотека одобрена: " + NAMES[t] + "! Получено " + LOAN[t] + " слитков. Долг: " + total(t)
                + ". Платёж " + daily(t) + " списывается каждое утро.", ChatFormatting.GREEN);
        sound(p, SoundEvents.PLAYER_LEVELUP);
        title(p, "Ипотека одобрена!", ChatFormatting.GREEN);
        msg(p, "Квартира готова! ПКМ ключом (или /ipoteka home) - зайти домой, /ipoteka leave - выйти.",
                ChatFormatting.GREEN);
    }

    public static void status(ServerPlayer p) {
        CompoundTag d = data(p);
        if (!hasLoan(d)) {
            String apt = d.getInt("apt") > 0 ? " Квартира: " + NAMES[d.getInt("apt") - 1] + "." : "";
            msg(p, "Ипотеки нет." + apt + " Выплачено ипотек: " + d.getInt("wins") + ". Золота: " + count(p)
                    + ". Кредитный рейтинг: " + rating(d) + "/100. Всего выплачено банку: "
                    + d.getInt("paidTotal"), ChatFormatting.AQUA);
        } else {
            int t = d.getInt("tier") - 1;
            msg(p, NAMES[t] + " | Долг: " + d.getInt("debt") + " | платёж/день: " + d.getInt("daily")
                    + " | дней до конца срока: " + Math.max(0, d.getInt("daysLeft"))
                    + " | просрочек: " + d.getInt("missed") + " | золота у тебя: " + count(p)
                    + " | рейтинг: " + rating(d) + "/100", ChatFormatting.AQUA);
        }
        if (d.getInt("micro") > 0) {
            msg(p, "МФО: долг " + d.getInt("micro") + ", дней: " + d.getInt("microDays"), ChatFormatting.RED);
        }
    }

    public static void pay(ServerPlayer p, int amount) {
        CompoundTag d = data(p);
        if (!hasLoan(d)) {
            msg(p, "Платить нечего - ипотеки нет.", ChatFormatting.AQUA);
            return;
        }
        int debt = d.getInt("debt");
        int want = amount <= 0 ? debt : Math.min(amount, debt);
        int pay = Math.min(want, count(p));
        if (pay <= 0) {
            msg(p, "У тебя нет золотых слитков.", ChatFormatting.RED);
            return;
        }
        take(p, pay);
        d.putInt("paidTotal", d.getInt("paidTotal") + pay);
        d.putInt("debt", debt - pay);
        sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP);
        msg(p, "Внесено " + pay + ". Остаток долга: " + (debt - pay), ChatFormatting.GREEN);
        if (debt - pay <= 0) win(p, d);
    }

    public static void work(ServerPlayer p) {
        CompoundTag d = data(p);
        long now = p.serverLevel().getGameTime();
        long last = d.getLong("lastWork");
        long cooldown = 6000L; // 5 минут
        if (last != 0 && now - last < cooldown) {
            msg(p, "Смена ещё не окончена. Приходи через " + ((cooldown - (now - last)) / 20) + " сек.",
                    ChatFormatting.RED);
            return;
        }
        int pay = 2 + p.getRandom().nextInt(4); // 2..5
        d.putLong("lastWork", now);
        give(p, pay);
        msg(p, "Подработка курьером: +" + pay + " слитков. Ипотека сама себя не выплатит.", ChatFormatting.YELLOW);
    }

    static void win(ServerPlayer p, CompoundTag d) {
        int wins = d.getInt("wins") + 1;
        d.putInt("apt", d.getInt("tier"));
        d.putInt("tier", 0);
        d.putInt("debt", 0);
        d.putInt("daily", 0);
        d.putInt("daysLeft", 0);
        d.putInt("missed", 0);
        d.putInt("wins", wins);
        addRating(d, 10);
        sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
        title(p, "ИПОТЕКА ЗАКРЫТА!", ChatFormatting.GOLD);
        giveStack(p, new ItemStack(Items.DIAMOND, 5));
        giveStack(p, new ItemStack(Items.GOLDEN_APPLE, 1));
        p.server.getPlayerList().broadcastSystemMessage(
                Component.literal("[ДолгоБанк] " + p.getName().getString()
                        + " полностью выплатил ипотеку! Невероятно. Выплачено ипотек: " + wins)
                        .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        msg(p, "ПОЗДРАВЛЯЕМ! Ипотека закрыта. Квартира твоя навсегда. Награда: 5 алмазов и золотое яблоко. "
                + "Квартиру можно продать: /ipoteka sell", ChatFormatting.GREEN);
    }

    // ---------- МФО ----------

    public static void micro(ServerPlayer p) {
        CompoundTag d = data(p);
        if (d.getInt("micro") > 0) {
            msg(p, "МФО: сначала верни прошлый займ!", ChatFormatting.RED);
            return;
        }
        d.putInt("micro", MICRO_OWE);
        d.putInt("microDays", MICRO_DAYS);
        give(p, MICRO_GET);
        msg(p, "Займ одобрен за 1 минуту! +" + MICRO_GET + " слитков. Вернуть " + MICRO_OWE + " через "
                + MICRO_DAYS + " дня. Мелким шрифтом: коллекторы.", ChatFormatting.YELLOW);
    }

    public static void microRepay(ServerPlayer p) {
        CompoundTag d = data(p);
        int micro = d.getInt("micro");
        if (micro <= 0) {
            msg(p, "МФО: долгов нет.", ChatFormatting.AQUA);
            return;
        }
        int paid = Math.min(micro, count(p));
        if (paid <= 0) {
            msg(p, "МФО: у тебя нет слитков.", ChatFormatting.RED);
            return;
        }
        take(p, paid);
        d.putInt("micro", micro - paid);
        msg(p, "МФО: внесено " + paid + ", остаток " + (micro - paid), ChatFormatting.GREEN);
    }

    private static void microDay(ServerPlayer p, CompoundTag d) {
        int micro = d.getInt("micro");
        if (micro <= 0) return;
        int days = d.getInt("microDays") - 1;
        d.putInt("microDays", days);
        if (days > 0) {
            msg(p, "МФО напоминает: долг " + micro + ", осталось дней: " + days, ChatFormatting.YELLOW);
            return;
        }
        int paid = Math.min(count(p), micro);
        take(p, paid);
        micro -= paid;
        if (micro > 0) {
            micro += micro / 2 + 1;
            d.putInt("microDays", 1);
            addRating(d, -5);
            msg(p, "МФО: не хватило! Долг вырос до " + micro + ". Коллекторы выехали.", ChatFormatting.RED);
            summonCollectors(p, 2);
        } else {
            msg(p, "МФО: займ автоматически погашен.", ChatFormatting.GREEN);
        }
        d.putInt("micro", micro);
    }

    // ---------- ежедневные платежи ----------

    public static void checkDay(ServerPlayer p) {
        CompoundTag d = data(p);
        long today = p.serverLevel().getDayTime() / DAY;
        boolean active = hasLoan(d) || d.getInt("micro") > 0 || d.getInt("apt") > 0;
        if (!d.contains("lastDay") || !active) {
            d.putLong("lastDay", today);
            return;
        }
        long last = d.getLong("lastDay");
        int guard = 0;
        while (last < today && guard++ < 10) {
            last++;
            d.putLong("lastDay", last);
            if (hasLoan(d)) dailyPayment(p, d);
            microDay(p, d);
            RandomEvents.run(p, d);
        }
        if (last < today) d.putLong("lastDay", today);
    }

    private static void dailyPayment(ServerPlayer p, CompoundTag d) {
        int debt = d.getInt("debt");
        int due = Math.min(d.getInt("daily"), debt);
        int paid = Math.min(count(p), due);
        take(p, paid);
        d.putInt("paidTotal", d.getInt("paidTotal") + paid);
        debt -= paid;
        int daysLeft = d.getInt("daysLeft") - 1;
        d.putInt("daysLeft", daysLeft);

        if (paid >= due) {
            addRating(d, 1);
            sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP);
            msg(p, "Автосписание: -" + paid + ". Остаток долга: " + debt, ChatFormatting.GOLD);
        } else {
            int shortfall = due - paid;
            int penalty = (int) Math.ceil(shortfall * 0.5) + 1;
            debt += penalty;
            int missed = d.getInt("missed") + 1;
            d.putInt("missed", missed);
            addRating(d, -10);
            sound(p, SoundEvents.VILLAGER_NO);
            msg(p, "НЕ ХВАТИЛО СРЕДСТВ! Списано " + paid + " из " + due + ". Штраф +" + penalty
                    + ". Долг: " + debt + ". Просрочек: " + missed, ChatFormatting.RED);
            summonCollectors(p, Math.min(missed, 4));
        }

        if (daysLeft < 0 && debt > 0) {
            int pen = Math.max(1, debt / 10);
            debt += pen;
            msg(p, "Срок ипотеки истёк! Пеня +" + pen + ". Долг: " + debt, ChatFormatting.DARK_RED);
            summonCollectors(p, 3);
        }

        d.putInt("debt", debt);
        if (debt <= 0) win(p, d);
    }

    public static void summonCollectors(ServerPlayer p, int n) {
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < n; i++) {
            Zombie z = EntityType.ZOMBIE.create(level);
            if (z == null) continue;
            double ang = p.getRandom().nextDouble() * Math.PI * 2;
            double x = p.getX() + Math.cos(ang) * 6;
            double zz = p.getZ() + Math.sin(ang) * 6;
            z.moveTo(x, p.getY(), zz, p.getYRot(), 0);
            z.setCustomName(Component.literal("Коллектор").withStyle(ChatFormatting.DARK_RED));
            z.setCustomNameVisible(true);
            z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); // не горит на солнце
            z.addTag("ipoteka_temp");
            z.setTarget(p);
            level.addFreshEntity(z);
        }
        sound(p, SoundEvents.ANVIL_LAND);
        msg(p, "К тебе вышли коллекторы (" + n + "). Они не шутят!", ChatFormatting.DARK_RED);
    }

    public static void hud(ServerPlayer p) {
        CompoundTag d = data(p);
        if (!hasLoan(d) && d.getInt("micro") <= 0) return;
        String s = "";
        if (hasLoan(d)) {
            s = "Долг: " + d.getInt("debt") + " | платёж: " + d.getInt("daily") + "/день | дней: "
                    + Math.max(0, d.getInt("daysLeft")) + " | ";
        }
        if (d.getInt("micro") > 0) {
            s += "МФО: " + d.getInt("micro") + " | ";
        }
        p.displayClientMessage(Component.literal(s + "у тебя: " + count(p)).withStyle(ChatFormatting.GOLD), true);
    }
}
