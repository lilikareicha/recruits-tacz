package com.example.mcarecruits;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Settings. The server ones are per world (serverconfig/mcarecruits-server.toml) and are sent to
 * players when they join; the client ones are per player (config/mcarecruits-client.toml).
 */
public final class Config {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    // Server
    public static final ModConfigSpec.BooleanValue FAMILY_LINKS;
    public static final ModConfigSpec.BooleanValue LOOKS_FOR_OTHER_RECRUITS;
    public static final ModConfigSpec.BooleanValue APPEARANCE_EDITING;
    public static final ModConfigSpec.BooleanValue INTERACTION;
    public static final ModConfigSpec.BooleanValue NON_OWNERS_CAN_INTERACT;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LOCKED_EDITOR_FIELDS;
    public static final ModConfigSpec.BooleanValue FAMILY_MORALE;
    public static final ModConfigSpec.BooleanValue MOURNING;
    public static final ModConfigSpec.BooleanValue TRACK_RECRUITS;

    // Client
    public static final ModConfigSpec.BooleanValue TEAM_COLORS;

    static {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();

        FAMILY_LINKS = server
                .comment("A hired MCA villager's recruit keeps its place in the MCA family tree (spouse, parents, children).",
                        "Only affects villagers hired while this is on.")
                .define("familyLinks", true);
        LOOKS_FOR_OTHER_RECRUITS = server
                .comment("Recruits that weren't MCA villagers (patrols, recruits bought from nobles, spawn eggs,",
                        "recruits from before this mod) get a random MCA look.")
                .define("looksForOtherRecruits", true);
        APPEARANCE_EDITING = server
                .comment("The owner (or an operator) can open MCA's editor on their recruits (Appearance button, needle, comb).")
                .define("appearanceEditing", true);
        INTERACTION = server
                .comment("MCA's interaction screen (talk, gifts, rings) works on recruits.")
                .define("interaction", true);
        NON_OWNERS_CAN_INTERACT = server
                .comment("Players other than the owner can use the interaction screen on a recruit.")
                .define("nonOwnersCanInteract", true);
        LOCKED_EDITOR_FIELDS = server
                .comment("MCA editor values that can't be changed on recruits. Possible: Age, AgeState, Personality, Traits,",
                        "Mood, Memories, InfectionProgress, Gender. Locking Personality, Traits or the debug values",
                        "(Mood, Memories, InfectionProgress) also hides that editor page.")
                .defineList("lockedEditorFields",
                        List.of("Age", "AgeState", "Personality", "Traits", "Mood", "Memories", "InfectionProgress"),
                        o -> o instanceof String);
        FAMILY_MORALE = server
                .comment("Recruits fighting within 16 blocks of a living relative (spouse, parent, child, sibling,",
                        "including a player spouse) get Resistance I.")
                .define("familyMorale", true);
        MOURNING = server
                .comment("When a relative dies, MCA recruits in the family mourn: Weakness I for one minute.")
                .define("mourning", true);
        TRACK_RECRUITS = server
                .comment("Hired MCA recruits keep updating their position for MCA's villager tracker.")
                .define("trackRecruits", true);

        SERVER_SPEC = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        TEAM_COLORS = client
                .comment("Recruits in a faction wear a sash and armband in the faction's unit colour over their MCA clothes.")
                .define("teamColors", true);
        CLIENT_SPEC = client.build();
    }

    private Config() {
    }

    public static boolean isLocked(String key) {
        try {
            return LOCKED_EDITOR_FIELDS.get().contains(key);
        } catch (IllegalStateException notLoaded) {
            return List.of("Age", "AgeState", "Personality", "Traits", "Mood", "Memories", "InfectionProgress").contains(key);
        }
    }

    /** Reads a server setting, falling back to its default before the config is loaded. */
    public static boolean get(ModConfigSpec.BooleanValue value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }
}
