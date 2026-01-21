package com.tews.hrmbrain.addon.example;

import com.tews.hrmbrain.api.HrmApi;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(ExampleAddonMod.MODID)
public class ExampleAddonMod {
    public static final String MODID = "hrmbrain_example";

    public ExampleAddonMod(IEventBus modEventBus) {
        modEventBus.addListener(this::onCommonSetup);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            HrmApi api = HrmApi.get();
            api.registerRewardHook(ctx -> ctx.mob().getMainHandItem().isEmpty() ? -0.02f : 0.01f);
            api.registerTargetScoreHook(ctx -> ctx.candidate() instanceof Player ? 0.15f : 0.0f);
            api.registerWeaponScoreHook(ctx -> ctx.stack().getItem() instanceof SwordItem ? 1.5f : 0.0f);
        });
    }
}
