package net.conczin.mca.server.world.data;

import net.minecraft.server.level.ServerLevel;

import java.util.Iterator;

/** Compile-only outline of MCA's VillageManager. */
public class VillageManager implements Iterable<Village> {
    public static VillageManager get(ServerLevel world) {
        throw new UnsupportedOperationException("stub");
    }

    @Override
    public Iterator<Village> iterator() {
        throw new UnsupportedOperationException("stub");
    }
}
