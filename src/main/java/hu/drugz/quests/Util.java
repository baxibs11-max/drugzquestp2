package hu.drugz.quests;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.Map;
import java.util.function.Predicate;

public final class Util {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private Util() {}

    public static Component c(String s) {
        return LEGACY.deserialize(s);
    }

    public static void msg(Player p, String s) {
        p.sendMessage(c(s));
    }

    public static ItemStack splash(PotionType type, int amount) {
        ItemStack it = new ItemStack(Material.SPLASH_POTION, amount);
        ItemMeta m = it.getItemMeta();
        if (m instanceof PotionMeta pm) {
            pm.setBasePotionType(type);
            it.setItemMeta(pm);
        }
        return it;
    }

    public static boolean isSplash(ItemStack it, PotionType type) {
        if (it.getType() != Material.SPLASH_POTION) return false;
        ItemMeta m = it.getItemMeta();
        if (m instanceof PotionMeta pm) {
            PotionType t = pm.getBasePotionType();
            return t != null && t.equals(type);
        }
        return false;
    }

    public static boolean isSplashAny(ItemStack it, PotionType... types) {
        for (PotionType t : types) {
            if (isSplash(it, t)) return true;
        }
        return false;
    }

    public static ItemStack enchBook(Enchantment e, int level) {
        ItemStack b = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta m = b.getItemMeta();
        if (m instanceof EnchantmentStorageMeta es) {
            es.addStoredEnchant(e, level, true);
            b.setItemMeta(es);
        }
        return b;
    }

    public static ItemStack ench(Material m, Map<Enchantment, Integer> enchants) {
        ItemStack it = new ItemStack(m);
        it.addUnsafeEnchantments(enchants);
        return it;
    }

    public static ItemStack mendingBook() {
        ItemStack b = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta m = b.getItemMeta();
        if (m instanceof EnchantmentStorageMeta es) {
            es.addStoredEnchant(Enchantment.MENDING, 1, true);
            b.setItemMeta(es);
        }
        return b;
    }

    /** Odaadja a tárgyakat; ami nem fér el, a játékos lába elé dobja. */
    public static void give(Player p, ItemStack... items) {
        for (ItemStack it : items) {
            int left = it.getAmount();
            int max = Math.max(1, it.getMaxStackSize());
            while (left > 0) {
                int n = Math.min(left, max);
                ItemStack part = it.clone();
                part.setAmount(n);
                left -= n;
                Map<Integer, ItemStack> rest = p.getInventory().addItem(part);
                for (ItemStack r : rest.values()) {
                    p.getWorld().dropItemNaturally(p.getLocation(), r);
                }
            }
        }
    }

    public static int count(Player p, Predicate<ItemStack> test) {
        int n = 0;
        for (ItemStack it : p.getInventory().getStorageContents()) {
            if (it != null && !it.getType().isAir() && test.test(it)) n += it.getAmount();
        }
        return n;
    }

    public static void remove(Player p, Predicate<ItemStack> test, int amount) {
        ItemStack[] c = p.getInventory().getStorageContents();
        for (int i = 0; i < c.length && amount > 0; i++) {
            ItemStack it = c[i];
            if (it == null || it.getType().isAir() || !test.test(it)) continue;
            int take = Math.min(amount, it.getAmount());
            if (take >= it.getAmount()) {
                c[i] = null;
            } else {
                it.setAmount(it.getAmount() - take);
            }
            amount -= take;
        }
        p.getInventory().setStorageContents(c);
    }
}
