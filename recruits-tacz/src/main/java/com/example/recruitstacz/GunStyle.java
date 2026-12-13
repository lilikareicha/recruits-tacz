package com.example.recruitstacz;

import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.ExplosionData;

import java.util.Locale;

/**
 * How a recruit fights with each kind of gun. Edit these numbers to tune the behaviour.
 * Distances are blocks, times are ticks (20 per second).
 */
public enum GunStyle {
    //      max  close-in aim  pause  random spread autoClose burstNear burstFar prone      lonePr
    SNIPER (90,  0,       30,  30,    15,    0.2F,  0,        1,        1,       true,      true),
    DMR    (70,  0,       18,  14,    8,     0.45F, 0,        1,        1,       true,      false),
    RIFLE  (60,  0,       10,  8,     7,     1.0F,  20,       4,        3,       true,      false),
    SMG    (35,  18,      8,   8,     4,     1.2F,  35,       10,       5,       true,      false),
    MG     (70,  0,       15,  10,    4,     1.6F,  70,       25,       20,      true,      true),
    SHOTGUN(15,  10,      8,   12,    7,     1.0F,  0,        1,        1,       false,     false),
    PISTOL (25,  18,      6,   4,     5,     1.0F,  0,        1,        1,       false,     false),
    LAUNCHER(64, 0,       25,  40,    20,    0.6F,  0,        1,        1,       false,     false);

    public final double maxRange;
    /** Walk toward enemies farther than this; 0 means stay put. */
    public final double advanceBeyond;
    public final int reactionTicks;
    public final int pauseTicks;
    public final int pauseRandom;
    public final float spread;
    /** Use automatic fire inside this distance. */
    public final double autoRange;
    public final int burstNear;
    public final int burstFar;
    public final boolean prone;
    /** Goes prone even without a Hold Position order. */
    public final boolean proneWithoutOrder;

    GunStyle(double maxRange, double advanceBeyond, int reactionTicks, int pauseTicks, int pauseRandom,
             float spread, double autoRange, int burstNear, int burstFar, boolean prone, boolean proneWithoutOrder) {
        this.maxRange = maxRange;
        this.advanceBeyond = advanceBeyond;
        this.reactionTicks = reactionTicks;
        this.pauseTicks = pauseTicks;
        this.pauseRandom = pauseRandom;
        this.spread = spread;
        this.autoRange = autoRange;
        this.burstNear = burstNear;
        this.burstFar = burstFar;
        this.prone = prone;
        this.proneWithoutOrder = proneWithoutOrder;
    }

    public static GunStyle of(CommonGunIndex index) {
        // Anything that fires explosives is treated as a launcher, whatever its gun pack calls it.
        ExplosionData explosion = index.getBulletData().getExplosionData();
        if (explosion != null && explosion.isExplode()) return LAUNCHER;
        return switch (index.getType().toLowerCase(Locale.ROOT)) {
            case "sniper" -> SNIPER;
            case "dmr" -> DMR;
            case "smg" -> SMG;
            case "mg" -> MG;
            case "shotgun" -> SHOTGUN;
            case "pistol" -> PISTOL;
            case "rpg" -> LAUNCHER;
            default -> RIFLE;
        };
    }
}
