package net.conczin.mca;

import net.conczin.mca.entity.VillagerLike;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Compile-only outline of MCA's MCAClient. */
public class MCAClient {
    public static final Map<UUID, VillagerLike<?>> playerData = new HashMap<>();
}
