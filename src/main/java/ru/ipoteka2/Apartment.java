package ru.ipoteka2;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;

/** Квартиры: комната строится высоко в небе в личной клетке игрока. */
public final class Apartment {
    private Apartment() {}

    public static final int[] SIZE = {5, 7, 11};
    private static final int Y = 140;

    public static BlockPos origin(ServerPlayer p) {
        UUID u = p.getUUID();
        long h = u.getMostSignificantBits() ^ (u.getLeastSignificantBits() * 31L);
        int gx = (int) Math.floorMod(h, 1000L);
        int gz = (int) Math.floorMod(h >>> 20, 1000L);
        return new BlockPos(20000 + gx * 16, Y, 20000 + gz * 16);
    }

    private static void set(ServerLevel l, BlockPos o, int x, int y, int z, BlockState st) {
        l.setBlock(o.offset(x, y, z), st, 3);
    }

    public static void build(ServerPlayer p, int tier) {
        ServerLevel l = p.server.overworld();
        BlockPos o = origin(p);
        int s = SIZE[tier - 1];
        int h = tier == 3 ? 6 : 4;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState wall = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();
        BlockState floor = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState roof = Blocks.STONE_BRICKS.defaultBlockState();

        // чистим максимальную площадь (если раньше стояла квартира побольше)
        for (int cx = 0; cx < 11; cx++) {
            for (int cz = 0; cz < 11; cz++) {
                for (int cy = 0; cy <= 7; cy++) {
                    set(l, o, cx, cy, cz, air);
                }
            }
        }

        for (int x = 0; x < s; x++) {
            for (int z = 0; z < s; z++) {
                for (int y = 0; y <= h; y++) {
                    BlockState st;
                    boolean edge = x == 0 || z == 0 || x == s - 1 || z == s - 1;
                    boolean corner = (x == 0 || x == s - 1) && (z == 0 || z == s - 1);
                    if (y == 0) {
                        st = floor;
                    } else if (y == h) {
                        st = roof;
                    } else if (edge) {
                        boolean window = !corner && y >= 2 && y <= h - 2 && ((x + z) % 2 == 1);
                        st = window ? glass : wall;
                    } else {
                        st = air;
                    }
                    set(l, o, x, y, z, st);
                }
            }
        }

        // лампа
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        set(l, o, s / 2, h - 1, s / 2, lantern);
        if (tier >= 2) {
            set(l, o, 1, h - 1, 1, lantern);
            set(l, o, s - 2, h - 1, s - 2, lantern);
        }

        // кровать: ножная часть и изголовье
        BlockPos foot = o.offset(1, 1, 1);
        BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
        l.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT), 3);
        l.setBlock(foot.relative(Direction.SOUTH), bed.setValue(BedBlock.PART, BedPart.HEAD), 3);

        // сундук с набором новосёла
        BlockPos chest = o.offset(s - 2, 1, 1);
        l.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
        if (l.getBlockEntity(chest) instanceof ChestBlockEntity c) {
            c.setItem(0, new ItemStack(Items.BREAD, 8));
            c.setItem(1, new ItemStack(Items.TORCH, 16));
        }

        set(l, o, s - 2, 1, s - 2, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(l, o, s - 3, 1, s - 2, Blocks.FURNACE.defaultBlockState());

        if (tier >= 2) {
            set(l, o, 1, 1, s - 2, Blocks.BOOKSHELF.defaultBlockState());
            set(l, o, 2, 1, s - 2, Blocks.BOOKSHELF.defaultBlockState());
        }
        if (tier == 3) {
            set(l, o, 4, 1, s - 2, Blocks.JUKEBOX.defaultBlockState());
            set(l, o, 5, 1, s - 2, Blocks.BREWING_STAND.defaultBlockState());
            set(l, o, 3, 1, 1, Blocks.ENCHANTING_TABLE.defaultBlockState());
        }
    }

    public static void home(ServerPlayer p) {
        CompoundTag d = Bank.data(p);
        int t = d.getInt("apt");
        if (t <= 0) {
            Bank.msg(p, "У тебя нет квартиры. Возьми ипотеку: /ipoteka bank", ChatFormatting.RED);
            return;
        }
        ServerLevel ow = p.server.overworld();
        BlockPos o = origin(p);
        if (ow.getBlockState(o).isAir()) {
            build(p, t);
        }
        if (!d.getBoolean("inApt")) {
            d.putString("retDim", p.serverLevel().dimension().location().toString());
            d.putDouble("retX", p.getX());
            d.putDouble("retY", p.getY());
            d.putDouble("retZ", p.getZ());
        }
        d.putBoolean("inApt", true);
        int s = SIZE[t - 1];
        p.teleportTo(ow, o.getX() + s / 2 + 0.5, o.getY() + 1, o.getZ() + s / 2 + 0.5, p.getYRot(), 0.0F);
        Bank.msg(p, "Ты дома. Выйти: /ipoteka leave или ПКМ ключом.", ChatFormatting.GREEN);
    }

    public static void leave(ServerPlayer p) {
        CompoundTag d = Bank.data(p);
        if (!d.getBoolean("inApt")) {
            Bank.msg(p, "Ты и так не в квартире.", ChatFormatting.AQUA);
            return;
        }
        ServerLevel lv = null;
        String dim = d.getString("retDim");
        if (!dim.isEmpty()) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(dim));
            lv = p.server.getLevel(key);
        }
        if (lv == null) {
            toSpawn(p);
        } else {
            p.teleportTo(lv, d.getDouble("retX"), d.getDouble("retY"), d.getDouble("retZ"), p.getYRot(), 0.0F);
        }
        d.putBoolean("inApt", false);
        Bank.msg(p, "Ты вышел из квартиры.", ChatFormatting.GREEN);
    }

    /** Телепорт на спавн мира (на поверхность). */
    public static void toSpawn(ServerPlayer p) {
        ServerLevel lv = p.server.overworld();
        BlockPos sp = lv.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, lv.getSharedSpawnPos());
        p.teleportTo(lv, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, p.getYRot(), 0.0F);
    }

    public static void taxi(ServerPlayer p) {
        CompoundTag d = Bank.data(p);
        if (Bank.count(p) < 3) {
            Bank.msg(p, "Такси до центра стоит 3 слитка.", ChatFormatting.RED);
            return;
        }
        Bank.take(p, 3);
        d.putBoolean("inApt", false);
        toSpawn(p);
        Bank.msg(p, "Таксист Рашид довёз тебя до центра за 3 слитка. Сдачи нет.", ChatFormatting.YELLOW);
    }

    public static void sell(ServerPlayer p) {
        CompoundTag d = Bank.data(p);
        int t = d.getInt("apt");
        if (t <= 0) {
            Bank.msg(p, "Продавать нечего - квартиры нет.", ChatFormatting.RED);
            return;
        }
        if (Bank.hasLoan(d)) {
            Bank.msg(p, "Квартира в ипотеке - сначала выплати долг!", ChatFormatting.RED);
            return;
        }
        if (d.getBoolean("inApt")) {
            leave(p);
        }
        int gain = (int) Math.ceil(Bank.LOAN[t - 1] * 0.8);
        d.putInt("apt", 0);
        Bank.give(p, gain);
        Bank.msg(p, "Квартира продана за " + gain + " слитков. Начинай всё заново...", ChatFormatting.YELLOW);
    }
}
