package ru.ipoteka2;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Жители Ипотечнинска (обычные жители с именами и ролями). */
public final class Npc {
    private Npc() {}

    private static final String[][] CITIZENS = {
            {"banker", "Банкир Аркадий"},
            {"lombard", "Ломбардщик Семён"},
            {"shop", "Продавщица Галя"},
            {"babka", "Баба Люда"},
            {"ded", "Дед Михалыч"},
            {"gopnik", "Гопник Вован"},
            {"student", "Студент Ваня"},
            {"taxi", "Таксист Рашид"},
            {"bookie", "Букмекер Жора"},
            {"casino", "Крупье Эдик"},
            {"police", "Полицейский Сергеич"},
    };

    private static final String[] BABKA = {
            "Ой, милок, раньше ипотеки не было, и ничего - жили!",
            "Цены растут, а пенсия нет... Зайди, пирожком угощу.",
            "Не бери МФО, внучек. Это бабушкин тебе совет.",
    };
    private static final String[] DED = {
            "Я свою ипотеку выплатил в 1987... Хотя тогда её не было.",
            "Коллекторы? Да я их в окно... Ладно, не надо.",
            "Золото копи, а не трать на автоматы!",
    };
    private static final String[] GOPNIK = {
            "Э, слышь, мелочью богатый? Шучу. Не бей меня, полиция рядом.",
            "Тут район серьёзный. Кошелёк держи крепче.",
    };
    private static final String[] STUDENT = {
            "Я бы взял ипотеку, но у меня стипендия 3 слитка.",
            "Подработка курьером реально выручает: /ipoteka work.",
    };

    private static final String[] POLICE = {
            "Бить жителей нельзя. Штраф 6 слитков, и это ещё мягко.",
            "Коллекторы - не моя юрисдикция. Но держись.",
            "Хочешь совет? Плати вовремя.",
    };

    public static void spawnAround(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < CITIZENS.length; i++) {
            Villager v = EntityType.VILLAGER.create(level);
            if (v == null) continue;
            double ang = (Math.PI * 2 / CITIZENS.length) * i;
            v.moveTo(p.getX() + Math.cos(ang) * 6, p.getY(), p.getZ() + Math.sin(ang) * 6, 0, 0);
            v.setCustomName(Component.literal(CITIZENS[i][1]).withStyle(ChatFormatting.AQUA));
            v.setCustomNameVisible(true);
            v.addTag("ipoteka_npc");
            v.addTag("role_" + CITIZENS[i][0]);
            v.setPersistenceRequired();
            level.addFreshEntity(v);
        }
        Bank.msg(p, "Жители Ипотечнинска вышли на улицу. ПКМ по жителю - поговорить.", ChatFormatting.GREEN);
    }

    private static String role(Villager v) {
        for (String t : v.getTags()) {
            if (t.startsWith("role_")) return t.substring(5);
        }
        return "";
    }

    private static void say(ServerPlayer p, Villager v, String text) {
        p.sendSystemMessage(Component.literal("<" + v.getCustomName().getString() + "> " + text)
                .withStyle(ChatFormatting.WHITE));
    }

    private static String pick(ServerPlayer p, String[] arr) {
        return arr[p.getRandom().nextInt(arr.length)];
    }

    public static void talk(ServerPlayer p, Villager v) {
        switch (role(v)) {
            case "banker" -> {
                say(p, v, "Добро пожаловать в ДолгоБанк! Ипотека - это навсегда.");
                Menu.bank(p);
            }
            case "lombard" -> {
                say(p, v, "Несёшь ценности? Давай посмотрим.");
                Menu.lombard(p);
            }
            case "shop" -> {
                say(p, v, "Свежий хлеб, цены кусаются!");
                Menu.shop(p);
            }
            case "babka" -> {
                say(p, v, pick(p, BABKA));
                if (p.getRandom().nextInt(4) == 0) {
                    Bank.giveStack(p, new ItemStack(Items.PUMPKIN_PIE, 1));
                    Bank.msg(p, "Баба Люда дала тебе пирожок.", ChatFormatting.GREEN);
                }
            }
            case "ded" -> say(p, v, pick(p, DED));
            case "gopnik" -> say(p, v, pick(p, GOPNIK));
            case "student" -> say(p, v, pick(p, STUDENT));
            case "police" -> say(p, v, pick(p, POLICE));
            case "taxi" -> {
                say(p, v, "Довезу до центра за 3 слитка. Поехали?");
                Menu.row(p, Menu.btn("Поехали", "/ipoteka taxi"));
            }
            case "bookie" -> {
                say(p, v, "Ставки на курицу - дело верное! Почти.");
                Menu.races(p);
            }
            case "casino" -> {
                say(p, v, "Не везёт в ипотеке - повезёт в слотах!");
                Menu.slots(p);
            }
            default -> say(p, v, "Здрасьте.");
        }
    }
}
