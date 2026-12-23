package hu.drugz.quests;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DrugzQuests extends JavaPlugin implements CommandExecutor, TabCompleter {
    private final Map<UUID, PlayerState> states = new ConcurrentHashMap<>();
    private final Map<UUID, PermissionAttachment> attachments = new ConcurrentHashMap<>();

    private File dataFile;
    private YamlConfiguration data;
    private NamespacedKey npcKey;
    private NamespacedKey raidKey;
    private DropTags tags;
    private RaidManager raids;
    private Quests quests;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        npcKey = new NamespacedKey(this, "npc");
        raidKey = new NamespacedKey(this, "raid");
        tags = new DropTags(this);
        raids = new RaidManager(this);
        quests = new Quests(this);

        dataFile = new File(getDataFolder(), "players.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);

        getServer().getPluginManager().registerEvents(new Listeners(this), this);
        for (String name : List.of("drog", "labor", "szallito", "quest", "kuldetes", "ec")) {
            PluginCommand pc = getCommand(name);
            if (pc != null) {
                pc.setExecutor(this);
                pc.setTabCompleter(this);
            }
        }

        Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, raids::tick, 40L, 40L);
        Bukkit.getScheduler().runTaskTimer(this, this::saveAll, 1200L, 1200L);

        for (Player p : Bukkit.getOnlinePlayers()) applyPerms(p);
    }

    @Override
    public void onDisable() {
        if (raids != null) raids.clearAll();
        saveAll();
    }

    // ------------------------------------------------------------------ elérések

    public Quests quests() { return quests; }
    public RaidManager raids() { return raids; }
    public DropTags tags() { return tags; }
    public NamespacedKey npcKey() { return npcKey; }
    public NamespacedKey raidKey() { return raidKey; }

    // ------------------------------------------------------------------ játékos állapot

    public PlayerState state(UUID id) {
        return states.computeIfAbsent(id, this::load);
    }

    public PlayerState peek(UUID id) {
        return states.get(id);
    }

    private PlayerState load(UUID id) {
        PlayerState s = new PlayerState();
        ConfigurationSection c = data.getConfigurationSection("players." + id);
        if (c != null) {
            s.onlineSeconds = c.getLong("onlineSeconds");
            s.introPhase = c.getInt("introPhase");
            s.retrySeconds = c.getLong("retrySeconds");
            s.completed = c.getInt("completed");
            s.active = c.getInt("active");
            s.startTime = c.getLong("startTime");
            s.cooldownUntil = c.getLong("cooldownUntil");
            s.q4Prompted = c.getBoolean("q4Prompted");
            s.q4Answered = c.getBoolean("q4Answered");
            s.q4Read = c.getBoolean("q4Read");
            s.stringNoCd = c.getBoolean("stringNoCd");
            s.ecAccess = c.getBoolean("ecAccess");
            s.kills = c.getInt("kills");
        }
        return s;
    }

    public void saveAll() {
        for (Map.Entry<UUID, PlayerState> en : states.entrySet()) {
            String k = "players." + en.getKey() + ".";
            PlayerState s = en.getValue();
            data.set(k + "onlineSeconds", s.onlineSeconds);
            data.set(k + "introPhase", s.introPhase);
            data.set(k + "retrySeconds", s.retrySeconds);
            data.set(k + "completed", s.completed);
            data.set(k + "active", s.active);
            data.set(k + "startTime", s.startTime);
            data.set(k + "cooldownUntil", s.cooldownUntil);
            data.set(k + "q4Prompted", s.q4Prompted);
            data.set(k + "q4Answered", s.q4Answered);
            data.set(k + "q4Read", s.q4Read);
            data.set(k + "stringNoCd", s.stringNoCd);
            data.set(k + "ecAccess", s.ecAccess);
            data.set(k + "kills", s.kills);
        }
        try {
            data.save(dataFile);
        } catch (IOException ex) {
            getLogger().warning("Mentési hiba: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ /string jogosultság

    /** A 10. küldetés (/string várakozás nélkül) és a 25. küldetés (/ec) jutalma: jogosultságok, minden belépéskor újra. */
    public void applyPerms(Player p) {
        PlayerState s = state(p.getUniqueId());
        if (!s.stringNoCd && !s.ecAccess) return;
        removeAttachment(p.getUniqueId());
        PermissionAttachment a = p.addAttachment(this);
        if (s.stringNoCd) a.setPermission("drugz.string.nocd", true);
        if (s.ecAccess) a.setPermission("drugzquests.ec", true);
        attachments.put(p.getUniqueId(), a);
    }

    public void removeAttachment(UUID id) {
        PermissionAttachment a = attachments.remove(id);
        if (a != null) {
            try {
                a.remove();
            } catch (IllegalArgumentException ignored) {
                // már eltávolítva
            }
        }
    }

    // ------------------------------------------------------------------ időzítő

    private void tick() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerState s = state(p.getUniqueId());
            if (s.introPhase == 0) {
                if (++s.onlineSeconds >= 3600) quests.sendAsk(p, s);
            } else if (s.introPhase == 2) {
                if (++s.retrySeconds >= 600) quests.sendAsk(p, s);
            }
            if (s.active == 4 && !s.q4Prompted && now >= s.startTime + 120_000L) {
                quests.q4Prompt(p, s);
            }
        }
    }

    // ------------------------------------------------------------------ parancsok

    private void spawnNpc(Player p, Npc npc) {
        Location loc = p.getLocation();
        loc.setYaw(loc.getYaw() + 180f);
        loc.setPitch(0f);
        p.getWorld().spawn(loc, Villager.class, v -> {
            v.setAI(false);
            v.setProfession(npc.profession);
            v.customName(Util.c("&e" + npc.display));
            v.setCustomNameVisible(true);
            v.setInvulnerable(true);
            v.setSilent(true);
            v.setPersistent(true);
            v.setRemoveWhenFarAway(false);
            v.setCollidable(false);
            v.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, npc.name());
        });
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String n = cmd.getName().toLowerCase(Locale.ROOT);
        switch (n) {
            case "drog", "labor", "szallito" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Csak játékos használhatja.");
                    return true;
                }
                Npc npc = Npc.valueOf(n.toUpperCase(Locale.ROOT));
                spawnNpc(p, npc);
                Util.msg(p, "&aLerakva: &f" + npc.display);
            }
            case "quest" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Csak játékos használhatja.");
                    return true;
                }
                quests.show(p);
            }
            case "ec" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Csak játékos használhatja.");
                    return true;
                }
                if (!p.hasPermission("drugzquests.ec")) {
                    Util.msg(p, "&cEhhez a 25. küldetést kell teljesítened.");
                    return true;
                }
                p.openInventory(p.getEnderChest());
            }
            case "kuldetes" -> {
                if (args.length >= 2 && args[0].equalsIgnoreCase("start")) {
                    Player t = Bukkit.getPlayerExact(args[1]);
                    if (t == null) {
                        sender.sendMessage(Util.c("&cA játékos nincs fent."));
                        return true;
                    }
                    quests.forceStart(sender, t);
                } else {
                    sender.sendMessage(Util.c("&eHasználat: /kuldetes start <játékos>"));
                }
            }
            default -> { }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (cmd.getName().equalsIgnoreCase("kuldetes")) {
            if (args.length == 1) {
                out.add("start");
            } else if (args.length == 2) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                        out.add(p.getName());
                    }
                }
            }
        }
        return out;
    }
}
