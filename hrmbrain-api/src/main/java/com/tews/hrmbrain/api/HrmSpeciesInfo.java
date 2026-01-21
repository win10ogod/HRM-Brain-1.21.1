package com.tews.hrmbrain.api;

import net.minecraft.resources.ResourceLocation;

public record HrmSpeciesInfo(ResourceLocation id, int kills, int deaths, float value, float[] highState) {
}
