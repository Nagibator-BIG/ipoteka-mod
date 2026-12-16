package ru.ipoteka2;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Случайные события раз в игровой день. */
public final class RandomEvents {
    private RandomEvents() {}

    public static void run(ServerPlayer p, CompoundTag d) {
        if (d.getInt("apt") <= 0 && !Bank.hasLoan(d)) return;
        if (p.getRandom().nextInt(100) >= 35) return;

        switch (p.getRandom().nextInt(9)) {
            case 0 -> {
                int c = Math.min(Bank.count(p), 2 + p.getRandom().nextInt(3));
                Bank.take(p, c);
                Bank.msg(p, "Сосед сверху затопил квартиру! Ремонт обошёлся в " + c + ".", ChatFormatting.RED);
            }
            case 1 -> {
                int b = 2 + p.getRandom().nextInt(3);
                Bank.give(p, b);
                Bank.msg(p, "Тебе дали премию на работе: +" + b + " слитков!", ChatFormatting.GREEN);
            }
            case 2 -> {
                int c = Math.min(Bank.count(p), 2);
                Bank.take(p, c);
                Bank.msg(p, "Квитанция за коммуналку: -" + c + ". Отопление дорожает.", ChatFormatting.YELLOW);
            }
            case 3 -> {
                Bank.giveStack(p, new ItemStack(Items.PUMPKIN_PIE, 2));
                Bank.msg(p, "Баба Люда из подъезда угостила пирожками.", ChatFormatting.GREEN);
            }
            case 4 -> {
                int b = 4 + p.getRandom().nextInt(4);
                Bank.give(p, b);
                Bank.msg(p, "Богатый дядя из другого города прислал тебе +" + b + " слитков.",
                        ChatFormatting.GREEN);
            }
            case 5 -> {
                int c = Math.min(Bank.count(p), 3);
                Bank.take(p, c);
                Bank.msg(p, "Проверка из жилконторы: штраф за неправильный мусор -" + c + ".",
                        ChatFormatting.RED);
            }
            case 6 -> Bank.msg(p, "Кто-то написал на стене подъезда: «Ипотека - это навсегда». Печально, но правда.",
                    ChatFormatting.GRAY);
            case 7 -> {
                Bank.giveStack(p, new ItemStack(Items.BREAD, 3));
                Bank.msg(p, "Мама позвонила и передала сумку с едой: +3 хлеба.", ChatFormatting.GREEN);
            }
            default -> Bank.msg(p, "Сосед снизу стучит шваброй в потолок. Ночью ремонт - это святое.",
                    ChatFormatting.GRAY);
        }
    }
}
