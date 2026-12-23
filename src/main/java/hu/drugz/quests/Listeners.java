package hu.drugz.quests;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.PiglinBrute;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Listeners implements Listener {
    private final DrugzQuests pl;

    public Listeners(DrugzQuests pl) {
        this.pl = pl;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerState s = pl.state(p.getUniqueId());
        pl.applyPerms(p);
        if (s.introPhase == 1) {
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                if (p.isOnline() && s.introPhase == 1) pl.quests().sendAsk(p, s);
            }, 100L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pl.raids().onPlayerGone(e.getPlayer().getUniqueId(), "kiléptél");
        pl.removeAttachment(e.getPlayer().getUniqueId());
        pl.saveAll();
    }

    /** Az "igen" / "nem" / "ki vagy" válaszok a chaten; ezeket csak a játékos látja. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        Player p = e.getPlayer();
        PlayerState s = pl.peek(p.getUniqueId());
        if (s == null) return;
        boolean intro = s.introPhase == 1;
        boolean q4 = s.active == 4 && s.q4Prompted && !s.q4Answered;
        if (!intro && !q4) return;

        String t = PlainTextComponentSerializer.plainText().serialize(e.message())
                .trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replaceAll("[?!.]+$", "").trim();
        String ans = null;
        if (intro && (t.equals("igen") || t.equals("nem") || t.equals("ki vagy"))) ans = t;
        else if (q4 && (t.equals("igen") || t.equals("nem"))) ans = t;
        if (ans == null) return;

        e.setCancelled(true);
        final String a = ans;
        Bukkit.getScheduler().runTask(pl, () -> pl.quests().answer(p, a));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        pl.raids().onPlayerGone(victim.getUniqueId(), "meghaltál");

        Player killer = victim.getKiller();
        if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) return;
        PlayerState ks = pl.peek(killer.getUniqueId());
        if (ks == null) return;

        long now = System.currentTimeMillis();
        boolean q1 = ks.active == 1;
        boolean q9 = ks.active == 9 && now <= ks.startTime + 3_600_000L;
        if (!q1 && !q9) return;

        List<ItemStack> drops = e.getDrops();
        List<ItemStack> tagged = new ArrayList<>();
        for (ItemStack it : drops) {
            if (it == null || it.getType().isAir()) continue;
            ItemStack c = it.clone();
            pl.tags().tag(c, killer.getUniqueId(), victim.getUniqueId(), now);
            tagged.add(c);
        }
        drops.clear();
        drops.addAll(tagged);
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent e) {
        LivingEntity dead = e.getEntity();
        pl.raids().onMobDeath(dead.getUniqueId());

        if (dead instanceof PiglinBrute) {
            Player k = dead.getKiller();
            if (k != null) pl.quests().credit(k, 11);
        } else if (dead instanceof ElderGuardian) {
            creditNearby(dead, 21);
        } else if (dead instanceof Warden) {
            creditNearby(dead, 22);
        } else if (dead instanceof Wither) {
            creditNearby(dead, 23);
        }
    }

    /** Főnököknél mindenki jóváírást kap, aki a halálukkor 50 blokkon belül volt. */
    private void creditNearby(LivingEntity dead, int quest) {
        for (Player p : dead.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(dead.getLocation()) <= 2500.0) {
                pl.quests().credit(p, quest);
            }
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Villager v)) return;
        String id = v.getPersistentDataContainer().get(pl.npcKey(), PersistentDataType.STRING);
        if (id == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        Npc npc = Npc.fromId(id);
        if (npc == null) return;
        pl.quests().interact(e.getPlayer(), npc);
    }
}
