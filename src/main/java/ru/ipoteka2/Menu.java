package ru.ipoteka2;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** Меню в чате с кликабельными кнопками. */
public final class Menu {
    private Menu() {}

    public static MutableComponent btn(String label, String cmd) {
        return Component.literal("[" + label + "]").withStyle(s -> s
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(cmd))));
    }

    public static void row(ServerPlayer p, MutableComponent... parts) {
        MutableComponent r = Component.empty();
        for (MutableComponent c : parts) {
            r.append(c).append(Component.literal(" "));
        }
        p.sendSystemMessage(r);
    }

    private static MutableComponent txt(String s, ChatFormatting c) {
        return Component.literal(s).withStyle(c);
    }

    public static void phone(ServerPlayer p) {
        CompoundTag d = Bank.data(p);
        p.sendSystemMessage(txt("=== Смартфон «Ипотечный» ===", ChatFormatting.GOLD));
        if (Bank.hasLoan(d)) {
            p.sendSystemMessage(txt("Долг по ипотеке: " + d.getInt("debt") + " | платёж: " + d.getInt("daily")
                    + "/день | осталось дней: " + Math.max(0, d.getInt("daysLeft")), ChatFormatting.YELLOW));
        } else {
            p.sendSystemMessage(txt("Ипотеки нет.", ChatFormatting.YELLOW));
        }
        if (d.getInt("micro") > 0) {
            p.sendSystemMessage(txt("Долг в МФО: " + d.getInt("micro") + " (дней: " + d.getInt("microDays") + ")",
                    ChatFormatting.RED));
        }
        p.sendSystemMessage(txt("Золота: " + Bank.count(p), ChatFormatting.YELLOW));
        row(p, btn("Банк", "/ipoteka bank"), btn("Статус", "/ipoteka status"),
                btn("Заплатить всё", "/ipoteka pay"), btn("Подработка", "/ipoteka work"));
        row(p, btn("Домой", "/ipoteka home"), btn("Выйти", "/ipoteka leave"),
                btn("Продать квартиру", "/ipoteka sell"));
        row(p, btn("Магазин", "/ipoteka shop"), btn("Ломбард", "/ipoteka lombard"),
                btn("МФО", "/ipoteka mfo"));
        row(p, btn("Бега", "/ipoteka races"), btn("Слоты", "/ipoteka slotsmenu"),
                btn("Такси", "/ipoteka taxi"), btn("Дубликат ключа", "/ipoteka newkey"));
        row(p, btn("Помощь", "/ipoteka help"));
    }

    public static void help(ServerPlayer p) {
        String[] lines = {
                "=== Как играть в «Ипотеку Навсегда» ===",
                "Валюта - золотые слитки (копай, меняй, подрабатывай: /ipoteka work).",
                "1) Возьми ипотеку в банке: /ipoteka bank. Получишь золото и квартиру в небе.",
                "2) Каждое игровое утро банк сам списывает платёж. Хватает золота - рейтинг растёт.",
                "3) Не хватило - штраф, падает рейтинг, приходят коллекторы. Рейтинг ниже 60 - только студия, ниже 30 - отказ.",
                "4) Выплатил всё - получаешь награду, квартира твоя. Её можно продать (/ipoteka sell).",
                "5) Золото можно найти в шахте, заработать курьером, продать вещи в ломбарде, выиграть (или проиграть) в слотах и на бегах.",
                "6) Жители: оп вызывает их командой /ipoteka npc. ПКМ по жителю - поговорить. Не бей их - вызовут полицию.",
                "Смартфон (ПКМ) открывает главное меню. Потерял - скрафти: железо, редстоун, стеклянная панель."
        };
        for (String s : lines) {
            p.sendSystemMessage(txt(s, ChatFormatting.GRAY));
        }
    }

    public static void bank(ServerPlayer p) {
        p.sendSystemMessage(txt("=== ДолгоБанк ===  Валюта - золотой слиток", ChatFormatting.GOLD));
        for (int i = 0; i < Bank.NAMES.length; i++) {
            p.sendSystemMessage(txt((i + 1) + ") " + Bank.NAMES[i] + " (" + Apartment.SIZE[i] + "x"
                    + Apartment.SIZE[i] + "): получаешь " + Bank.LOAN[i] + ", вернуть " + Bank.total(i)
                    + " за " + Bank.TERM[i] + " дн. (" + Bank.RATE[i] + "%, платёж " + Bank.daily(i) + "/день)",
                    ChatFormatting.YELLOW));
            row(p, btn("Взять ипотеку " + (i + 1), "/ipoteka take " + (i + 1)));
        }
        row(p, btn("Статус", "/ipoteka status"), btn("Заплатить всё", "/ipoteka pay"),
                btn("Продать квартиру", "/ipoteka sell"));
    }

    public static void mfo(ServerPlayer p) {
        p.sendSystemMessage(txt("=== МФО «Займ до зарплаты» ===", ChatFormatting.RED));
        p.sendSystemMessage(txt("Берёшь " + Bank.MICRO_GET + ", отдаёшь " + Bank.MICRO_OWE + " через "
                + Bank.MICRO_DAYS + " дня. Просрочка - коллекторы!", ChatFormatting.YELLOW));
        row(p, btn("Взять займ", "/ipoteka micro"), btn("Вернуть", "/ipoteka microrepay"));
    }

    public static void shop(ServerPlayer p) {
        p.sendSystemMessage(txt("=== Магазин «Пятёрочка у дома» (цены в слитках) ===", ChatFormatting.GOLD));
        for (Shop.Good g : Shop.GOODS) {
            row(p, Component.literal(g.name() + " - " + g.price()).withStyle(ChatFormatting.YELLOW),
                    btn("Купить", "/ipoteka buy " + g.id()));
        }
    }

    public static void lombard(ServerPlayer p) {
        p.sendSystemMessage(txt("=== Ломбард «Золотой век» ===", ChatFormatting.GOLD));
        p.sendSystemMessage(txt("Возьми предмет в руку и жми кнопку - куплю всю стопку. Принимаю:", ChatFormatting.YELLOW));
        p.sendSystemMessage(txt(Shop.lombardList(), ChatFormatting.GRAY));
        row(p, btn("Продать то, что в руке", "/ipoteka sellitem"));
    }

    public static void slots(ServerPlayer p) {
        p.sendSystemMessage(txt("=== Автоматы «Удача навсегда» ===", ChatFormatting.LIGHT_PURPLE));
        row(p, btn("Ставка 1", "/ipoteka slots 1"), btn("Ставка 2", "/ipoteka slots 2"),
                btn("Ставка 4", "/ipoteka slots 4"), btn("Ставка 8", "/ipoteka slots 8"),
                btn("Ставка 16", "/ipoteka slots 16"));
    }

    public static void races(ServerPlayer p) {
        p.sendSystemMessage(txt("=== Куриные бега ===  Выигрыш x3", ChatFormatting.GOLD));
        for (int i = 0; i < Games.CHICKENS.length; i++) {
            row(p, Component.literal((i + 1) + ") " + Games.CHICKENS[i]).withStyle(ChatFormatting.YELLOW),
                    btn("2", "/ipoteka bet " + (i + 1) + " 2"),
                    btn("5", "/ipoteka bet " + (i + 1) + " 5"),
                    btn("10", "/ipoteka bet " + (i + 1) + " 10"));
        }
    }
}
