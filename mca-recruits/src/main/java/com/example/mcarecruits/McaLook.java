package com.example.mcarecruits;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The MCA look (genes, traits, skin, clothes, hair, eye colour...) is stored on the recruit in
 * NeoForge's persistent entity data, so it is saved with the recruit and survives restarts.
 */
public final class McaLook {
    public static final String KEY = "mcarecruits:look";
    private static final ResourceLocation MCA_VILLAGER = ResourceLocation.fromNamespaceAndPath("mca", "male_villager");

    private McaLook() {
    }

    /** Called while Recruits turns a villager into a recruit. */
    public static void copyFromVillager(AbstractRecruitEntity recruit, Villager villager) {
        if (!(villager instanceof VillagerLike<?> mcaVillager)) return;
        try {
            CompoundTag look = mcaVillager.toNbtForConversion();
            if (look != null && !look.isEmpty()) {
                recruit.getPersistentData().put(KEY, look);
            }
        } catch (Exception e) {
            McaRecruits.LOGGER.error("Could not copy the MCA look of {}", villager, e);
        }
    }

    @Nullable
    public static CompoundTag get(AbstractRecruitEntity recruit) {
        CompoundTag data = recruit.getPersistentData();
        return data.contains(KEY, Tag.TAG_COMPOUND) ? data.getCompound(KEY) : null;
    }

    public static void set(AbstractRecruitEntity recruit, CompoundTag look) {
        recruit.getPersistentData().put(KEY, look);
    }

    /** A new random MCA look (genes, skin, clothes, hair, personality, traits) for a recruit. */
    @Nullable
    public static CompoundTag randomLook(AbstractRecruitEntity recruit) {
        boolean female = recruit.getRandom().nextBoolean();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(
                ResourceLocation.fromNamespaceAndPath("mca", female ? "female_villager" : "male_villager"));
        Entity entity = type.create(recruit.level());
        if (!(entity instanceof VillagerLike<?> villager)) return null;

        // MCA picks skin tone from the biome and height, so put the villager where the recruit is.
        entity.moveTo(recruit.getX(), recruit.getY(), recruit.getZ(), recruit.getYRot(), recruit.getXRot());
        // A name stops MCA from picking one; the recruit keeps its own name anyway.
        entity.setCustomName(recruit.getCustomName() != null ? recruit.getCustomName() : recruit.getName());
        villager.initialize(MobSpawnType.NATURAL);
        return villager.toNbtForConversion();
    }

    /**
     * A hidden MCA villager, never added to the world, holding the given look. MCA's own code can
     * then read or change the look (pick clothes, hair, draw it...).
     */
    @Nullable
    public static VillagerLike<?> standIn(Level level, CompoundTag look) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(MCA_VILLAGER);
        Entity entity = type.create(level);
        if (entity instanceof VillagerLike<?> villager) {
            villager.readNbtForConversion(look.copy());
            return villager;
        }
        McaRecruits.LOGGER.warn("MCA villager type {} not found", MCA_VILLAGER);
        return null;
    }
}
