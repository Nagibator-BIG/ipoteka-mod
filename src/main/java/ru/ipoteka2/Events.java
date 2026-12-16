package ru.ipoteka2;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class Events {

    private static int run(CommandContext<CommandSourceStack> c, Consumer<ServerPlayer> f)
            throws CommandSyntaxException {
        f.accept(c.getSource().getPlayerOrException());
        return 1;
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(
                Commands.literal("ipoteka")
                        .executes(c -> run(c, Menu::phone))
                        .then(Commands.literal("phone").executes(c -> run(c, Menu::phone)))
                        .then(Commands.literal("help").executes(c -> run(c, Menu::help)))
                        .then(Commands.literal("taxi").executes(c -> run(c, Apartment::taxi)))
                        .then(Commands.literal("newkey").executes(c -> run(c, Bank::newKey)))
                        .then(Commands.literal("bank").executes(c -> run(c, Menu::bank)))
                        .then(Commands.literal("status").executes(c -> run(c, Bank::status)))
                        .then(Commands.literal("work").executes(c -> run(c, Bank::work)))
                        .then(Commands.literal("home").executes(c -> run(c, Apartment::home)))
                        .then(Commands.literal("leave").executes(c -> run(c, Apartment::leave)))
                        .then(Commands.literal("sell").executes(c -> run(c, Apartment::sell)))
                        .then(Commands.literal("shop").executes(c -> run(c, Menu::shop)))
                        .then(Commands.literal("lombard").executes(c -> run(c, Menu::lombard)))
                        .then(Commands.literal("sellitem").executes(c -> run(c, Shop::sellHand)))
                        .then(Commands.literal("mfo").executes(c -> run(c, Menu::mfo)))
                        .then(Commands.literal("micro").executes(c -> run(c, Bank::micro)))
                        .then(Commands.literal("microrepay").executes(c -> run(c, Bank::microRepay)))
                        .then(Commands.literal("races").executes(c -> run(c, Menu::races)))
                        .then(Commands.literal("slotsmenu").executes(c -> run(c, Menu::slots)))
                        .then(Commands.literal("take")
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 3))
                                        .executes(c -> run(c, p ->
                                                Bank.takeLoan(p, IntegerArgumentType.getInteger(c, "tier"))))))
                        .then(Commands.literal("pay")
                                .executes(c -> run(c, p -> Bank.pay(p, 0)))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(c -> run(c, p ->
                                                Bank.pay(p, IntegerArgumentType.getInteger(c, "amount"))))))
                        .then(Commands.literal("buy")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(c -> run(c, p ->
                                                Shop.buy(p, StringArgumentType.getString(c, "id"))))))
                        .then(Commands.literal("slots")
                                .then(Commands.argument("bet", IntegerArgumentType.integer(1, 16))
                                        .executes(c -> run(c, p ->
                                                Games.slots(p, IntegerArgumentType.getInteger(c, "bet"))))))
                        .then(Commands.literal("bet")
                                .then(Commands.argument("chicken", IntegerArgumentType.integer(1, 4))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 32))
                                                .executes(c -> run(c, p -> Games.bet(p,
                                                        IntegerArgumentType.getInteger(c, "chicken"),
                                                        IntegerArgumentType.getInteger(c, "amount")))))))
                        .then(Commands.literal("npc")
                                .requires(src -> src.hasPermission(2))
                                .executes(c -> run(c, Npc::spawnAround)))
        );
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 10 == 0) Games.raceTick(p);
        if (p.tickCount % 200 == 0) Crime.cleanup(p);
        if (p.tickCount % 20 != 0) return;
        Bank.checkDay(p);
        Bank.hud(p);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag d = Bank.data(p);
        if (!d.getBoolean("gotPhone")) {
            d.putBoolean("gotPhone", true);
            Bank.giveStack(p, new ItemStack(ModItems.PHONE.get()));
            Bank.msg(p, "Тебе выдали смартфон «Ипотечный». ПКМ - меню. Или команда /ipoteka",
                    net.minecraft.ChatFormatting.GOLD);
        }
        if (Bank.hasLoan(d)) {
            Bank.status(p);
        } else {
            Menu.bank(p);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Games.forget(p);
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        // долг и квартира сохраняются после смерти
        CompoundTag old = e.getOriginal().getPersistentData();
        if (old.contains(Bank.KEY)) {
            e.getEntity().getPersistentData().put(Bank.KEY, old.getCompound(Bank.KEY).copy());
        }
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Villager v)) return;
        if (!v.getTags().contains("ipoteka_npc")) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        if (e.getEntity() instanceof ServerPlayer p) {
            Npc.talk(p, v);
        }
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Villager)) return;
        if (e.getSource().getEntity() instanceof ServerPlayer p) {
            Crime.assault(p);
        }
    }
}
