package ru.ipoteka2;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, IpotekaMod.MODID);

    public static final RegistryObject<Item> PHONE =
            ITEMS.register("phone", () -> new PhoneItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KEY =
            ITEMS.register("key", () -> new KeyItem(new Item.Properties().stacksTo(1)));

    /** ПКМ - открывает меню смартфона. */
    public static class PhoneItem extends Item {
        public PhoneItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack st = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                Menu.phone(sp);
            }
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
    }

    /** ПКМ - домой / обратно. */
    public static class KeyItem extends Item {
        public KeyItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack st = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                if (Bank.data(sp).getBoolean("inApt")) {
                    Apartment.leave(sp);
                } else {
                    Apartment.home(sp);
                }
            }
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
    }
}
