package com.tews.hrmbrain.brain;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class SpeciesBrainData extends SavedData {
    private static final String DATA_NAME = "hrmbrain_species";
    private static final SavedData.Factory<SpeciesBrainData> FACTORY =
            new SavedData.Factory<>(SpeciesBrainData::new, SpeciesBrainData::load);

    private final Map<ResourceLocation, SpeciesBrain> brains = new HashMap<>();

    public SpeciesBrain get(ResourceLocation id) {
        return brains.computeIfAbsent(id, key -> new SpeciesBrain(key, key.hashCode()));
    }

    public Map<ResourceLocation, SpeciesBrain> all() {
        return brains;
    }

    public void markDirty() {
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (SpeciesBrain brain : brains.values()) {
            list.add(brain.save());
        }
        tag.put("brains", list);
        return tag;
    }

    public static SpeciesBrainData load(CompoundTag tag, HolderLookup.Provider provider) {
        SpeciesBrainData data = new SpeciesBrainData();
        if (tag.contains("brains", Tag.TAG_LIST)) {
            ListTag list = tag.getList("brains", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag brainTag = list.getCompound(i);
                SpeciesBrain brain = SpeciesBrain.load(brainTag);
                data.brains.put(brain.speciesId(), brain);
            }
        }
        return data;
    }

    public static SpeciesBrainData get(ServerLevel level) {
        ServerLevel root = level.getServer().overworld();
        return root.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }
}
