package ru.ipoteka2;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Магазин и ломбард. */
public final class Shop {
    private Shop() {}

    public record Good(String id, String name, int price, Supplier<ItemStack> stack) {}

    public static final Good[] GOODS = {
            new Good("bread", "Хлеб x8", 2, () -> new ItemStack(Items.BREAD, 8)),
            new Good("beef", "Жареная говядина x8", 4, () -> new ItemStack(Items.COOKED_BEEF, 8)),
            new Good("torch", "Факелы x16", 1, () -> new ItemStack(Items.TORCH, 16)),
            new Good("bed", "Кровать", 3, () -> new ItemStack(Items.RED_BED, 1)),
            new Good("pick", "Железная кирка", 6, () -> new ItemStack(Items.IRON_PICKAXE, 1)),
            new Good("shield", "Щит", 4, () -> new ItemStack(Items.SHIELD, 1)),
            new Good("pie", "Тыквенный пирог x4", 2, () -> new ItemStack(Items.PUMPKIN_PIE, 4)),
            new Good("pearl", "Эндер-жемчуг", 12, () -> new ItemStack(Items.ENDER_PEARL, 1)),
            new Good("apple", "Золотое яблоко", 14, () -> new ItemStack(Items.GOLDEN_APPLE, 1)),
    };

    private static final Map<Item, Integer> VALUES = new HashMap<>();

    static {
        VALUES.put(Items.IRON_INGOT, 1);
        VALUES.put(Items.IRON_BLOCK, 9);
        VALUES.put(Items.GOLD_BLOCK, 9);
        VALUES.put(Items.DIAMOND, 6);
        VALUES.put(Items.DIAMOND_BLOCK, 54);
        VALUES.put(Items.EMERALD, 4);
        VALUES.put(Items.EMERALD_BLOCK, 36);
        VALUES.put(Items.NETHERITE_SCRAP, 10);
        VALUES.put(Items.ANCIENT_DEBRIS, 18);
        VALUES.put(Items.ENDER_PEARL, 3);
        VALUES.put(Items.BLAZE_ROD, 2);
        VALUES.put(Items.AMETHYST_SHARD, 1);
        VALUES.put(Items.NETHER_STAR, 80);
    }

    public static String lombardList() {
        return "железо 1, алмаз 6, изумруд 4, жемчуг эндера 3, блейз-род 2, незер. обломки 10, "
                + "древние обломки 18, блоки: железа 9, золота 9, алмаза 54, изумруда 36, звезда незера 80";
    }

    public static void buy(ServerPlayer p, String id) {
        for (Good g : GOODS) {
            if (g.id().equals(id)) {
                if (Bank.count(p) < g.price()) {
                    Bank.msg(p, "Не хватает слитков: нужно " + g.price(), ChatFormatting.RED);
                    return;
                }
                Bank.take(p, g.price());
                Bank.giveStack(p, g.stack().get());
                Bank.msg(p, "Куплено: " + g.name() + " за " + g.price(), ChatFormatting.GREEN);
                return;
            }
        }
        Bank.msg(p, "Нет такого товара.", ChatFormatting.RED);
    }

    public static void sellHand(ServerPlayer p) {
        ItemStack st = p.getMainHandItem();
        int v = st.isEmpty() ? 0 : VALUES.getOrDefault(st.getItem(), 0);
        if (v <= 0) {
            Bank.msg(p, "Ломбард: это не принимаем. Возьми в руку что-то ценное.", ChatFormatting.RED);
            return;
        }
        int total = v * st.getCount();
        st.setCount(0);
        Bank.give(p, total);
        Bank.msg(p, "Ломбард: выручка " + total + " слитков.", ChatFormatting.GREEN);
    }
}
