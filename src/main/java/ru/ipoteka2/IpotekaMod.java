package ru.ipoteka2;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(IpotekaMod.MODID)
public class IpotekaMod {
    public static final String MODID = "ipoteka_navsegda";

    public IpotekaMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        modBus.addListener(this::onTab);
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private void onTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(ModItems.PHONE.get());
            e.accept(ModItems.KEY.get());
        }
    }
}
