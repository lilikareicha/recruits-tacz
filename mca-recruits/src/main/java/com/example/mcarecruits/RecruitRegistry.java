package com.example.mcarecruits;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Remembers which UUIDs belong to living MCA recruits, even while they're in unloaded chunks, so
 * their family tree entry can be updated (for example widowed) when it's needed.
 */
public class RecruitRegistry extends SavedData {
    private static final String NAME = "mcarecruits_recruits";
    private final Set<UUID> recruits = new HashSet<>();

    public static RecruitRegistry get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(RecruitRegistry::new, RecruitRegistry::load, null), NAME);
    }

    private static RecruitRegistry load(CompoundTag tag, HolderLookup.Provider provider) {
        RecruitRegistry registry = new RecruitRegistry();
        ListTag list = tag.getList("Recruits", Tag.TAG_INT_ARRAY);
        for (Tag entry : list) {
            registry.recruits.add(NbtUtils.loadUUID(entry));
        }
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (UUID id : recruits) {
            list.add(NbtUtils.createUUID(id));
        }
        tag.put("Recruits", list);
        return tag;
    }

    public boolean contains(UUID id) {
        return recruits.contains(id);
    }

    public void add(UUID id) {
        if (recruits.add(id)) setDirty();
    }

    public void remove(UUID id) {
        if (recruits.remove(id)) setDirty();
    }
}
