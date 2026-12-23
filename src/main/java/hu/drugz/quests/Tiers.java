package hu.drugz.quests;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Gyakori / közepes / ritka besorolás az 1. küldetés jutalmához. */
public final class Tiers {
    public static final int COMMON = 0;
    public static final int MEDIUM = 1;
    public static final int RARE = 2;

    private static final Set<String> RARE_EXACT = new HashSet<>(Arrays.asList(
            "NETHER_STAR", "ELYTRA", "TOTEM_OF_UNDYING", "ENCHANTED_GOLDEN_APPLE", "BEACON",
            "DRAGON_EGG", "DRAGON_HEAD", "TRIDENT", "MACE", "HEAVY_CORE", "CONDUIT",
            "HEART_OF_THE_SEA", "END_CRYSTAL", "WITHER_SKELETON_SKULL", "SHULKER_SHELL",
            "DIAMOND_BLOCK", "EMERALD_BLOCK", "MUSIC_DISC_PIGSTEP", "MUSIC_DISC_OTHERSIDE",
            "MUSIC_DISC_5", "NETHERITE_UPGRADE_SMITHING_TEMPLATE"));

    private static final Set<String> MEDIUM_EXACT = new HashSet<>(Arrays.asList(
            "GOLDEN_APPLE", "ENCHANTED_BOOK", "EXPERIENCE_BOTTLE", "ENDER_PEARL", "ENDER_EYE",
            "ENDER_CHEST", "ANCIENT_DEBRIS", "BLAZE_ROD", "GHAST_TEAR", "NAME_TAG", "SADDLE",
            "BREEZE_ROD", "ECHO_SHARD", "RECOVERY_COMPASS", "TRIAL_KEY", "OMINOUS_TRIAL_KEY",
            "OMINOUS_BOTTLE", "SPONGE", "WET_SPONGE", "NAUTILUS_SHELL", "PHANTOM_MEMBRANE",
            "ENCHANTING_TABLE", "LODESTONE", "RESPAWN_ANCHOR", "GOLD_BLOCK", "SKELETON_SKULL",
            "ZOMBIE_HEAD", "CREEPER_HEAD", "PLAYER_HEAD", "TURTLE_HELMET"));

    private Tiers() {}

    public static int base(Material m) {
        String n = m.name();
        if (RARE_EXACT.contains(n) || n.startsWith("NETHERITE_") || n.endsWith("SHULKER_BOX")) {
            return RARE;
        }
        if (MEDIUM_EXACT.contains(n) || n.contains("DIAMOND") || n.contains("EMERALD")
                || n.startsWith("MUSIC_DISC_") || n.endsWith("_SMITHING_TEMPLATE")) {
            return MEDIUM;
        }
        return COMMON;
    }

    /** Egy szinttel feljebb lép, ha a tárgy varázsolt. */
    public static int tier(ItemStack it) {
        int t = base(it.getType());
        ItemMeta m = it.getItemMeta();
        if (m != null) {
            boolean enchanted = m.hasEnchants()
                    || (m instanceof EnchantmentStorageMeta es && es.hasStoredEnchants());
            if (enchanted) t = Math.min(RARE, t + 1);
        }
        return t;
    }

    public static int score(ItemStack it) {
        int ench = 0;
        ItemMeta m = it.getItemMeta();
        if (m != null) {
            for (int l : m.getEnchants().values()) ench += l;
            if (m instanceof EnchantmentStorageMeta es) {
                for (int l : es.getStoredEnchants().values()) ench += l;
            }
        }
        return tier(it) * 100000 + ench * 100;
    }
}
