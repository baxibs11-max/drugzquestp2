package hu.drugz.quests;

import org.bukkit.entity.Villager;

public enum Npc {
    DROG("Díler", "&8[&cDíler&8]&f", Villager.Profession.NITWIT),
    LABOR("Laboráns", "&8[&bLaboráns&8]&f", Villager.Profession.CLERIC),
    SZALLITO("Szállító", "&8[&6Szállító&8]&f", Villager.Profession.CARTOGRAPHER);

    public final String display;
    public final String tag;
    public final Villager.Profession profession;

    Npc(String display, String tag, Villager.Profession profession) {
        this.display = display;
        this.tag = tag;
        this.profession = profession;
    }

    public static Npc fromId(String id) {
        if (id == null) return null;
        try {
            return valueOf(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
