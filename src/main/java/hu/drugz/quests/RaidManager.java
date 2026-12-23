package hu.drugz.quests;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.entity.Bogged;
import org.bukkit.entity.Drowned;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Evoker;
import org.bukkit.entity.Husk;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pillager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Ravager;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Stray;
import org.bukkit.entity.Vindicator;
import org.bukkit.entity.Witch;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Raid jellegű küldetések:
 * 5. küldetés: 5 hullám raider mob.
 * 24. küldetés: 10 hullám élőhalott, mind teljes netherite szettben.
 */
public final class RaidManager {
    /** 5. küldetés: pillager, vindicator, evoker, witch, ravager */
    private static final int[][] TABLE = {
            {6, 3, 0, 0, 0},
            {8, 5, 0, 1, 0},
            {8, 6, 2, 2, 0},
            {10, 8, 2, 3, 1},
            {12, 10, 3, 4, 3}
    };

    /**
     * 24. küldetés: a 10. hullámban ennyi lesz belőlük, előtte arányosan kevesebb.
     * zombi, husk, drowned, zombi falusi, csontváz, stray, bogged, wither csontváz, zombi teve
     */
    private static final int[] UNDEAD_MAX = {10, 8, 6, 5, 10, 8, 6, 5, 3};
    /** Melyik hullámtól jelenik meg az adott fajta. */
    private static final int[] UNDEAD_START = {1, 1, 1, 1, 1, 1, 1, 4, 5};

    private static final class Raid {
        final UUID player;
        final int quest;
        final Set<UUID> mobs = new HashSet<>();
        int wave = 0;
        boolean waiting = true;

        Raid(UUID player, int quest) {
            this.player = player;
            this.quest = quest;
        }
    }

    private final DrugzQuests pl;
    private final Map<UUID, Raid> raids = new HashMap<>();
    private final Random random = new Random();

    public RaidManager(DrugzQuests pl) {
        this.pl = pl;
    }

    public static int totalWaves(int quest) {
        return quest == 24 ? 10 : 5;
    }

    public boolean isActive(UUID id) {
        return raids.containsKey(id);
    }

    public int wave(UUID id) {
        Raid r = raids.get(id);
        return r == null ? 0 : r.wave;
    }

    private double spawnX() {
        return pl.getConfig().getDouble("raid.spawn-x", 1000);
    }

    private double spawnZ() {
        return pl.getConfig().getDouble("raid.spawn-z", 1100);
    }

    public void start(Player p, int quest) {
        if (raids.containsKey(p.getUniqueId())) return;
        Raid r = new Raid(p.getUniqueId(), quest);
        raids.put(p.getUniqueId(), r);
        Util.msg(p, "&c&lFigyelem! &fA rendőrség 10 másodperc múlva megérkezik (X: "
                + (int) spawnX() + ", Z: " + (int) spawnZ() + " felől). Készülj fel!");
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (raids.get(r.player) == r) nextWave(r);
        }, 200L);
    }

    private void nextWave(Raid r) {
        Player p = Bukkit.getPlayer(r.player);
        if (p == null || !p.isOnline() || p.isDead()) {
            fail(r, "a játékos nincs jelen");
            return;
        }
        r.wave++;
        Util.msg(p, "&c&l" + r.wave + ". hullám &7érkezik! &8(" + r.wave + "/" + totalWaves(r.quest) + ")");
        World w = p.getWorld();
        if (r.quest == 5) {
            int[] c = TABLE[r.wave - 1];
            spawnMany(r, w, Pillager.class, c[0], false);
            spawnMany(r, w, Vindicator.class, c[1], false);
            spawnMany(r, w, Evoker.class, c[2], false);
            spawnMany(r, w, Witch.class, c[3], false);
            spawnMany(r, w, Ravager.class, c[4], false);
        } else {
            int[] n = new int[UNDEAD_MAX.length];
            for (int i = 0; i < n.length; i++) {
                n[i] = r.wave >= UNDEAD_START[i] ? (int) Math.ceil(UNDEAD_MAX[i] * r.wave / 10.0) : 0;
            }
            spawnMany(r, w, Zombie.class, n[0], true);
            spawnMany(r, w, Husk.class, n[1], true);
            spawnMany(r, w, Drowned.class, n[2], true);
            spawnMany(r, w, ZombieVillager.class, n[3], true);
            spawnMany(r, w, Skeleton.class, n[4], true);
            spawnMany(r, w, Stray.class, n[5], true);
            spawnMany(r, w, Bogged.class, n[6], true);
            spawnMany(r, w, WitherSkeleton.class, n[7], true);
            spawnCamelHusks(r, w, n[8]);
        }
        r.waiting = false;
    }

    private Location randomLocation(World w) {
        double x = spawnX() + (random.nextDouble() - 0.5) * 14.0;
        double z = spawnZ() + (random.nextDouble() - 0.5) * 14.0;
        int y = w.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z)) + 1;
        return new Location(w, x, y, z);
    }

    private static void netherite(LivingEntity e) {
        EntityEquipment eq = e.getEquipment();
        if (eq == null) return;
        eq.setHelmet(new ItemStack(Material.NETHERITE_HELMET));
        eq.setChestplate(new ItemStack(Material.NETHERITE_CHESTPLATE));
        eq.setLeggings(new ItemStack(Material.NETHERITE_LEGGINGS));
        eq.setBoots(new ItemStack(Material.NETHERITE_BOOTS));
        // A netherite felszerelés sosem dobódik el, így nem lehet belőle gyűjteni.
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HAND, EquipmentSlot.OFF_HAND}) {
            eq.setDropChance(slot, 0f);
        }
    }

    private <T extends Mob> void spawnMany(Raid r, World w, Class<T> type, int n, boolean undead) {
        for (int i = 0; i < n; i++) {
            Location loc = randomLocation(w);
            T e = w.spawn(loc, type, m -> {
                m.setPersistent(true);
                m.setRemoveWhenFarAway(false);
                m.getPersistentDataContainer().set(pl.raidKey(), PersistentDataType.BYTE, (byte) 1);
                if (undead) {
                    // A nap ne égesse el őket
                    m.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 36000, 0, false, false));
                }
            });
            if (undead) {
                netherite(e);
            } else {
                EntityEquipment eq = e.getEquipment();
                if (eq != null) {
                    if (e instanceof Pillager && eq.getItemInMainHand().getType().isAir()) {
                        eq.setItemInMainHand(new ItemStack(Material.CROSSBOW));
                    } else if (e instanceof Vindicator && eq.getItemInMainHand().getType().isAir()) {
                        eq.setItemInMainHand(new ItemStack(Material.IRON_AXE));
                    }
                }
            }
            r.mobs.add(e.getUniqueId());
        }
    }

    private static EntityType findType(String key) {
        return Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(key));
    }

    /** Zombi teve (Camel Husk) a hátán egy Parched csontvázzal. */
    private void spawnCamelHusks(Raid r, World w, int n) {
        EntityType camel = findType("camel_husk");
        EntityType parched = findType("parched");
        if (camel == null) return;
        for (int i = 0; i < n; i++) {
            Location loc = randomLocation(w);
            Entity c = w.spawnEntity(loc, camel);
            prepare(c);
            r.mobs.add(c.getUniqueId());
            if (parched != null) {
                Entity rider = w.spawnEntity(loc, parched);
                prepare(rider);
                if (rider instanceof LivingEntity le) netherite(le);
                r.mobs.add(rider.getUniqueId());
                c.addPassenger(rider);
            }
        }
    }

    private void prepare(Entity e) {
        e.setPersistent(true);
        e.getPersistentDataContainer().set(pl.raidKey(), PersistentDataType.BYTE, (byte) 1);
        if (e instanceof LivingEntity le) {
            le.setRemoveWhenFarAway(false);
            le.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 36000, 0, false, false));
        }
    }

    /** 2 másodpercenként: ellenőrzi a hullámot és a mobokat a játékos felé tereli. */
    public void tick() {
        for (Raid r : new ArrayList<>(raids.values())) {
            Player p = Bukkit.getPlayer(r.player);
            if (p == null || !p.isOnline() || p.isDead()) {
                fail(r, "a játékos nincs jelen");
                continue;
            }
            if (r.waiting) continue;

            r.mobs.removeIf(id -> {
                Entity e = Bukkit.getEntity(id);
                return e != null && (e.isDead() || !e.isValid());
            });

            if (r.mobs.isEmpty()) {
                if (r.wave >= totalWaves(r.quest)) {
                    raids.remove(r.player);
                    pl.quests().raidDone(p, r.quest);
                } else {
                    r.waiting = true;
                    Util.msg(p, "&aA hullámnak vége! &7A következő 10 másodperc múlva jön.");
                    Bukkit.getScheduler().runTaskLater(pl, () -> {
                        if (raids.get(r.player) == r) nextWave(r);
                    }, 200L);
                }
                continue;
            }

            Location target = p.getLocation();
            for (UUID id : r.mobs) {
                Entity e = Bukkit.getEntity(id);
                if (e instanceof Mob m && m.getWorld().equals(p.getWorld())) {
                    if (m.getLocation().distanceSquared(target) > 24.0 * 24.0) {
                        m.getPathfinder().moveTo(target);
                    }
                    m.setTarget(p);
                }
            }
        }
    }

    public void onMobDeath(UUID mob) {
        for (Raid r : raids.values()) r.mobs.remove(mob);
    }

    public void onPlayerGone(UUID player, String reason) {
        Raid r = raids.get(player);
        if (r != null) fail(r, reason);
    }

    private void fail(Raid r, String reason) {
        raids.remove(r.player);
        for (UUID id : r.mobs) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) e.remove();
        }
        r.mobs.clear();
        Player p = Bukkit.getPlayer(r.player);
        if (p != null && p.isOnline()) {
            Util.msg(p, "&cA tanya védelme megbukott (" + reason
                    + "). Jobb klikk a Dílerre, ha újra akarod kezdeni.");
        }
    }

    public void clearAll() {
        for (Raid r : new ArrayList<>(raids.values())) {
            raids.remove(r.player);
            for (UUID id : r.mobs) {
                Entity e = Bukkit.getEntity(id);
                if (e != null) e.remove();
            }
        }
    }
}
