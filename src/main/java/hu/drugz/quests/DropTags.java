package hu.drugz.quests;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

/** A megölt játékos dropjait jelöli meg: ki ölte meg, kit, és mikor. */
public final class DropTags {
    private final NamespacedKey killer;
    private final NamespacedKey victim;
    private final NamespacedKey time;

    public DropTags(JavaPlugin pl) {
        killer = new NamespacedKey(pl, "dq_killer");
        victim = new NamespacedKey(pl, "dq_victim");
        time = new NamespacedKey(pl, "dq_time");
    }

    public void tag(ItemStack it, UUID k, UUID v, long t) {
        ItemMeta m = it.getItemMeta();
        if (m == null) return;
        PersistentDataContainer d = m.getPersistentDataContainer();
        d.set(killer, PersistentDataType.STRING, k.toString());
        d.set(victim, PersistentDataType.STRING, v.toString());
        d.set(time, PersistentDataType.LONG, t);
        it.setItemMeta(m);
    }

    public boolean isFrom(ItemStack it, UUID k) {
        if (!it.hasItemMeta()) return false;
        String s = it.getItemMeta().getPersistentDataContainer().get(killer, PersistentDataType.STRING);
        return s != null && s.equals(k.toString());
    }

    public UUID victim(ItemStack it) {
        if (!it.hasItemMeta()) return null;
        String s = it.getItemMeta().getPersistentDataContainer().get(victim, PersistentDataType.STRING);
        if (s == null) return null;
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public long time(ItemStack it) {
        if (!it.hasItemMeta()) return -1L;
        Long t = it.getItemMeta().getPersistentDataContainer().get(time, PersistentDataType.LONG);
        return t == null ? -1L : t;
    }
}
