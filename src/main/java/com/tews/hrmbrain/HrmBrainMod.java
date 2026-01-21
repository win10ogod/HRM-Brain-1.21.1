package com.tews.hrmbrain;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.tews.hrmbrain.ai.HrmBrainEvents;
import com.tews.hrmbrain.config.HrmConfig;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(HrmBrainMod.MODID)
public class HrmBrainMod {
    public static final String MODID = "hrmbrain";
    public static final Logger LOGGER = LogUtils.getLogger();

    public HrmBrainMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, HrmConfig.SPEC);
        NeoForge.EVENT_BUS.register(new HrmBrainEvents());
        if (FMLEnvironment.dist.isClient()) {
            modContainer.registerExtensionPoint(IConfigScreenFactory.class, (mc, parent) -> new ConfigurationScreen(modContainer, parent));
        }
    }
}
