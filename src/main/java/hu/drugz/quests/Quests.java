package hu.drugz.quests;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class Quests {
    public static final int COUNT = 25;
    private static final long HOUR = 3_600_000L;

    private static final String[] NAMES = {
            "Első vér", "Alapanyag-beszerzés", "A labor", "Szállítás", "Rendőrségi razzia",
            "Szélhámos szállítók", "Nether-összeköttetés", "Pénzmosás", "A főnök vadászata", "A király",
            "Bastion-portya", "Fegyverraktár", "Rendőrkapitány", "Nether csempészút", "Győzelmi menet",
            "Termelés", "Gyógyszerlabor", "Riasztórendszer", "Tengeri útvonal", "Erőd",
            "Mélytengeri őr", "A csend őre", "A Wither", "Páncélos razzia", "A kartell királya"
    };

    private record Req(String label, Predicate<ItemStack> test, int amount) {}

    private final DrugzQuests pl;
    private final NamespacedKey bookKey;

    public Quests(DrugzQuests pl) {
        this.pl = pl;
        this.bookKey = new NamespacedKey(pl, "dq_book");
    }

    // ------------------------------------------------------------------ adatok

    public static String name(int q) {
        return NAMES[q - 1];
    }

    /** Hol kell leadni. null = automatikusan teljesül (raid: 5. és 24. küldetés). */
    public static Npc turnIn(int q) {
        return switch (q) {
            case 2, 3, 7, 14, 17, 18 -> Npc.LABOR;
            case 4, 19 -> Npc.SZALLITO;
            case 5, 24 -> null;
            default -> Npc.DROG;
        };
    }

    /** Hány ölés kell az ölős küldetésekhez. */
    private static int killsNeeded(int q) {
        return switch (q) {
            case 11 -> 10;
            case 21 -> 2;
            case 22, 23 -> 1;
            default -> 0;
        };
    }

    private static List<String> lines(int q) {
        return switch (q) {
            case 1 -> List.of("Ölj meg egy játékost, és hozd el a legjobb tárgyát.");
            case 2 -> List.of("Gyűjts alapanyagot a laborhoz: 64 cukornád, 32 kaktusz és 16 pókszem.");
            case 3 -> List.of("Főzz 10 dobható Instant Health II bájitalt a laborban.",
                    "A hozzávalókat neked kell összeszedned.");
            case 4 -> List.of("Vidd el a csomagot a Szállítónak. Ne olvasd el!");
            case 5 -> List.of("Védd meg a tanyát: 5 hullám raider érkezik.");
            case 6 -> List.of("Hozz egy Trial Chamberből 20 Breeze Rodot és 1 Trial Key-t.");
            case 7 -> List.of("Hozz a Netherből 32 nether wartot, 16 blaze rodot és 1 wither skeleton koponyát.");
            case 8 -> List.of("Hozz 640 smaragdot.");
            case 9 -> List.of("1 órán belül ölj meg 3 különböző játékost,",
                    "és hozz tőlük egy-egy tárgyat (a legjobbat).");
            case 10 -> List.of("Hozz 640 aranyalmát és 320 pókhálót a további bandaháborúkhoz.");
            case 11 -> List.of("Ölj meg 10 Piglin Brutot egy Bastion Remnantben.");
            case 12 -> List.of("Hozz 320 nyilat, 16 dobható Instant Damage II bájitalt és 32 ender pearlt.");
            case 13 -> List.of("Hozz 3 Ominous Bannert (a raid-kapitányok dobják).");
            case 14 -> List.of("Hozz 16 Ancient Debrist és 8 aranyblokkot.");
            case 15 -> List.of("Hozz 3 Ominous Trial Key-t.");
            case 16 -> List.of("Hozz 500 búzát, 250 sárgarépát és 250 burgonyát.");
            case 17 -> List.of("Hozz 10-10 dobható Regeneration II, Fire Resistance,",
                    "Strength II és Speed II bájitalt.");
            case 18 -> List.of("Hozz 20 Sculk Sensort és 5 Sculk Shriekert.",
                    "(Silk Touch kell hozzájuk, Ancient Cityben vannak.)");
            case 19 -> List.of("Hozz 1 Heart of the Sea-t és 1 Tridentet.");
            case 20 -> List.of("Hozz 128 obszidiánt és 64 Crying Obsidiant.");
            case 21 -> List.of("Ölj meg 2 Elder Guardiant, és hozz 2 wet spongeot.");
            case 22 -> List.of("Ölj meg 1 Wardent.");
            case 23 -> List.of("Ölj meg 1 Withert, és hozd a Nether Start.");
            case 24 -> List.of("Védd meg a tanyát: 10 hullám élőhalott érkezik,",
                    "mind teljes netherite szettben.");
            case 25 -> List.of("Hozz 20 gyémánt-, 20 arany- és 20 smaragdblokkot.");
            default -> List.of();
        };
    }

    private static String flavor(int q) {
        return switch (q) {
            case 2 -> "Jó, hogy itt vagy. Kell az alapanyag a laborhoz.";
            case 3 -> "A labor már működik, ideje főzni.";
            case 4 -> "Van egy csomagom, aminek el kell jutnia a Szállítóhoz.";
            case 5 -> "Baj van! A rendőrség razziát tart a tanyán.";
            case 6 -> "Egy banda a Trial Chambersben rejtegeti a szállítmányát, a Breeze-ek őrzik. Szélhámos szállítók.";
            case 7 -> "A Nether is kell nekünk.";
            case 8 -> "Tiszta pénz kell, a smaragd mindenkinek jó.";
            case 9 -> "A konkurens főnök emberei kezdenek kényelmesek lenni. Vadássz rájuk.";
            case 10 -> "Közeleg a bandaháború, készülnünk kell.";
            case 11 -> "A rivális banda egy Bastionban tanyázik. Verd ki őket onnan.";
            case 12 -> "A háborúhoz fegyverek kellenek.";
            case 13 -> "A rendőrség kapitányai ellenünk dolgoznak. Tedd el láb alól őket.";
            case 14 -> "A Nether kincsei nélkül nem megyünk sehova.";
            case 15 -> "Az Ominous Trial Chamberek kincse kell nekünk.";
            case 16 -> "Ideje, hogy a tanyának saját termelése legyen.";
            case 17 -> "A gyógyszerlabor bővül, nagy a kereslet.";
            case 18 -> "Riasztórendszert építünk, hogy ne érjen minket meglepetés.";
            case 19 -> "Új tengeri útvonalra van szükség a szállításhoz.";
            case 20 -> "Erődöt húzunk a tanya köré.";
            case 21 -> "A tenger mélyén őrök vigyáznak a szállítmányra.";
            case 22 -> "A mélyből egy szörny figyel minket. Hallgattasd el.";
            case 23 -> "A kartell főnökét el kell tenni láb alól.";
            case 24 -> "Visszajöttek! A rendőrség most páncélba öltözött élőhalottakkal támad.";
            case 25 -> "Ez az utolsó adó. Utána minden a tiéd.";
            default -> "";
        };
    }

    private String coords(Npc n) {
        return pl.getConfig().getString("coords." + n.name().toLowerCase(), "?");
    }

    private List<Req> reqs(int q) {
        return switch (q) {
            case 2 -> List.of(mat("cukornád", Material.SUGAR_CANE, 64),
                    mat("kaktusz", Material.CACTUS, 32),
                    mat("pókszem", Material.SPIDER_EYE, 16));
            case 3 -> List.of(splash("dobható Instant Health II bájital", 10, PotionType.STRONG_HEALING));
            case 6 -> List.of(mat("Breeze Rod", Material.BREEZE_ROD, 20),
                    mat("Trial Key", Material.TRIAL_KEY, 1));
            case 7 -> List.of(mat("nether wart", Material.NETHER_WART, 32),
                    mat("blaze rod", Material.BLAZE_ROD, 16),
                    mat("wither skeleton koponya", Material.WITHER_SKELETON_SKULL, 1));
            case 8 -> List.of(mat("smaragd", Material.EMERALD, 640));
            case 10 -> List.of(mat("aranyalma", Material.GOLDEN_APPLE, 640),
                    mat("pókháló", Material.COBWEB, 320));
            case 12 -> List.of(mat("nyíl", Material.ARROW, 320),
                    splash("dobható Instant Damage II bájital", 16, PotionType.STRONG_HARMING),
                    mat("ender pearl", Material.ENDER_PEARL, 32));
            case 13 -> List.of(new Req("Ominous Banner", Quests::isOminousBanner, 3));
            case 14 -> List.of(mat("Ancient Debris", Material.ANCIENT_DEBRIS, 16),
                    mat("aranyblokk", Material.GOLD_BLOCK, 8));
            case 15 -> List.of(mat("Ominous Trial Key", Material.OMINOUS_TRIAL_KEY, 3));
            case 16 -> List.of(mat("búza", Material.WHEAT, 500),
                    mat("sárgarépa", Material.CARROT, 250),
                    mat("burgonya", Material.POTATO, 250));
            case 17 -> List.of(splash("dobható Regeneration II bájital", 10, PotionType.STRONG_REGENERATION),
                    splash("dobható Fire Resistance bájital", 10,
                            PotionType.FIRE_RESISTANCE, PotionType.LONG_FIRE_RESISTANCE),
                    splash("dobható Strength II bájital", 10, PotionType.STRONG_STRENGTH),
                    splash("dobható Speed II bájital", 10, PotionType.STRONG_SWIFTNESS));
            case 18 -> List.of(mat("Sculk Sensor", Material.SCULK_SENSOR, 20),
                    mat("Sculk Shrieker", Material.SCULK_SHRIEKER, 5));
            case 19 -> List.of(mat("Heart of the Sea", Material.HEART_OF_THE_SEA, 1),
                    mat("Trident", Material.TRIDENT, 1));
            case 20 -> List.of(mat("obszidián", Material.OBSIDIAN, 128),
                    mat("Crying Obsidian", Material.CRYING_OBSIDIAN, 64));
            case 21 -> List.of(mat("wet sponge", Material.WET_SPONGE, 2));
            case 23 -> List.of(mat("Nether Star", Material.NETHER_STAR, 1));
            case 25 -> List.of(mat("gyémántblokk", Material.DIAMOND_BLOCK, 20),
                    mat("aranyblokk", Material.GOLD_BLOCK, 20),
                    mat("smaragdblokk", Material.EMERALD_BLOCK, 20));
            default -> List.of();
        };
    }

    private static Req mat(String label, Material m, int amount) {
        return new Req(label, it -> it.getType() == m, amount);
    }

    private static Req splash(String label, int amount, PotionType... types) {
        return new Req(label, it -> Util.isSplashAny(it, types), amount);
    }

    /** Az Ominous Banner egy fehér banner, amin 8 minta van (loomon nem készíthető). */
    private static boolean isOminousBanner(ItemStack it) {
        if (it.getType() != Material.WHITE_BANNER) return false;
        ItemMeta m = it.getItemMeta();
        if (m == null) return false;
        if (m.hasItemName() && m.itemName() instanceof TranslatableComponent tc
                && "block.minecraft.ominous_banner".equals(tc.key())) {
            return true;
        }
        return m instanceof BannerMeta bm && bm.numberOfPatterns() >= 7;
    }

    private void say(Npc n, Player p, String text) {
        Util.msg(p, n.tag + " " + text);
    }

    // ------------------------------------------------------------------ bevezető (???)

    public void sendAsk(Player p, PlayerState s) {
        s.introPhase = 1;
        s.retrySeconds = 0;
        Util.msg(p, "&8[&7???&8]&f szia srác, érdekel egy kis plusz hozam?");
        Util.msg(p, "&7Válaszolj a chaten: &aigen&7 / &cnem&7 / &eki vagy");
        pl.saveAll();
    }

    public void answer(Player p, String a) {
        PlayerState s = pl.state(p.getUniqueId());
        Util.msg(p, "&7Te: &f" + a);
        if (s.introPhase == 1) {
            if (a.equals("nem")) {
                s.introPhase = 2;
                s.retrySeconds = 0;
                Util.msg(p, "&8[&7???&8]&f Ahogy akarod. Még jelentkezem.");
            } else if (a.equals("igen")) {
                startFirst(p, s, false);
            } else if (a.equals("ki vagy")) {
                startFirst(p, s, true);
            }
        } else if (s.active == 4 && s.q4Prompted && !s.q4Answered) {
            s.q4Answered = true;
            s.q4Read = a.equals("igen");
            if (s.q4Read) {
                say(Npc.DROG, p, "&7Hát igen... a Szállító majd eldönti, mit szól hozzá.");
            } else {
                say(Npc.DROG, p, "&7Jól van, így kell ezt csinálni.");
            }
        }
        pl.saveAll();
    }

    private void startFirst(Player p, PlayerState s, boolean reveal) {
        s.introPhase = 3;
        s.active = 1;
        s.startTime = System.currentTimeMillis();
        String who = "&8[&7???&8]&f";
        if (reveal) {
            who = "&8[&7ZgurD_&8]&f";
            Util.msg(p, who + " ZgurD_ vagyok DrugZ_ titkos unokatestvére.");
        }
        Util.msg(p, who + " A tanya még épül, de már van egy melóm neked.");
        for (String l : lines(1)) Util.msg(p, who + " " + l);
        Util.msg(p, who + " Az " + coords(Npc.DROG) + " koordinátán találsz meg, keresd a Dílert (jobb klikk).");
        Util.msg(p, "&8A /quest paranccsal bármikor megnézheted a küldetésed.");
        pl.saveAll();
    }

    public void q4Prompt(Player p, PlayerState s) {
        s.q4Prompted = true;
        say(Npc.DROG, p, "Elolvastad a papírt? Írd be a chatre: &aigen&f vagy &cnem&f.");
        pl.saveAll();
    }

    /** /kuldetes start játékosnév */
    public void forceStart(CommandSender sender, Player t) {
        PlayerState s = pl.state(t.getUniqueId());
        if (s.active > 0 || s.completed > 0) {
            sender.sendMessage(Util.c("&e" + t.getName() + " küldetése már elindult (aktív: "
                    + s.active + ", teljesített: " + s.completed + ")."));
            return;
        }
        sendAsk(t, s);
        sender.sendMessage(Util.c("&aElindítva neki: " + t.getName()));
    }

    // ------------------------------------------------------------------ ölések

    /** Egy ölés jóváírása az aktív ölős küldetéshez. */
    public void credit(Player p, int quest) {
        PlayerState s = pl.peek(p.getUniqueId());
        if (s == null || s.active != quest) return;
        int need = killsNeeded(quest);
        if (s.kills >= need) return;
        s.kills++;
        Util.msg(p, "&7 » &eHaladás: &f" + s.kills + "&7/&f" + need);
        pl.saveAll();
    }

    // ------------------------------------------------------------------ NPC interakció

    public void interact(Player p, Npc npc) {
        PlayerState s = pl.state(p.getUniqueId());
        if (s.introPhase != 3) {
            say(npc, p, "Téged nem ismerlek. Tűnj el innen.");
            return;
        }
        if (s.active == 0) {
            if (npc != Npc.DROG) {
                say(npc, p, "Új küldetésért a Dílerhez menj.");
                return;
            }
            if (s.completed >= COUNT) {
                say(npc, p, "Mindent megcsináltál, amit kértem. A tanya a tiéd.");
                return;
            }
            long left = s.cooldownUntil - System.currentTimeMillis();
            if (left > 0) {
                long min = (left + 59_999L) / 60_000L;
                say(npc, p, "Még " + min + " percet várnod kell, mielőtt újabb küldetést kapsz.");
                return;
            }
            startQuest(p, s, s.completed + 1);
            return;
        }

        int q = s.active;
        Npc target = turnIn(q);
        if (target == null) {
            // raid küldetés (5. és 24.)
            if (npc != Npc.DROG) {
                say(npc, p, "Ehhez nem hozzám tartozol. A Díler vár rád.");
                return;
            }
            if (pl.raids().isActive(p.getUniqueId())) {
                say(npc, p, "Védd meg a tanyát! Jönnek a hullámok.");
            } else {
                say(npc, p, "Újra nekifutsz? 10 másodperc múlva jönnek.");
                pl.raids().start(p, q);
            }
            return;
        }

        if (npc != target) {
            say(npc, p, "Ehhez nem hozzám tartozol. A " + target.display + " vár rád.");
            return;
        }
        switch (q) {
            case 1 -> turnInFirst(p, s, npc);
            case 4 -> turnInSzallito(p, s, npc);
            case 9 -> turnInHunt(p, s, npc);
            default -> turnInGeneric(p, s, npc, q);
        }
    }

    private void startQuest(Player p, PlayerState s, int q) {
        s.active = q;
        s.startTime = System.currentTimeMillis();
        s.q4Prompted = false;
        s.q4Answered = false;
        s.q4Read = false;
        s.kills = 0;

        Util.msg(p, Npc.DROG.tag + " &e&l" + q + ". küldetés: " + name(q));
        say(Npc.DROG, p, flavor(q));
        for (String l : lines(q)) Util.msg(p, "&7 » &f" + l);
        Npc t = turnIn(q);
        if (t != null) Util.msg(p, "&7 » &eLeadás: &f" + t.display + " &7(" + coords(t) + ")");
        if (q == 4) Util.give(p, makeBook());
        if (q == 9) Util.msg(p, "&7 » &cAz egy óra most kezdődik!");
        Util.msg(p, "&8A /quest paranccsal bármikor megnézheted.");
        pl.saveAll();
        if (q == 5 || q == 24) pl.raids().start(p, q);
    }

    private ItemStack makeBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta bm = (BookMeta) book.getItemMeta();
        bm.title(Component.text("FONTOS NE OLVASD EL"));
        bm.author(Component.text("Díler"));
        bm.addPages(Component.text("Mondtam, hogy ne olvasd el."));
        bm.getPersistentDataContainer().set(bookKey, PersistentDataType.BYTE, (byte) 1);
        book.setItemMeta(bm);
        return book;
    }

    private boolean isBook(ItemStack it) {
        return it.getType() == Material.WRITTEN_BOOK && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(bookKey, PersistentDataType.BYTE);
    }

    private void complete(PlayerState s) {
        s.completed = Math.max(s.completed, s.active);
        s.active = 0;
        s.startTime = 0;
        s.kills = 0;
        pl.saveAll();
    }

    // ------------------------------------------------------------------ leadások

    private void turnInGeneric(Player p, PlayerState s, Npc npc, int q) {
        int need = killsNeeded(q);
        if (need > 0 && s.kills < need) {
            say(npc, p, "Még nem végeztél a feladattal: " + s.kills + "/" + need + ".");
            return;
        }
        List<Req> rs = reqs(q);
        boolean ok = true;
        for (Req r : rs) {
            if (Util.count(p, r.test()) < r.amount()) ok = false;
        }
        if (!ok) {
            say(npc, p, "Még nincs meg mindened:");
            for (Req r : rs) {
                int have = Math.min(Util.count(p, r.test()), r.amount());
                Util.msg(p, "&7 - " + r.label() + ": &f" + have + "&7/&f" + r.amount());
            }
            return;
        }
        for (Req r : rs) Util.remove(p, r.test(), r.amount());

        ItemStack notch = new ItemStack(Material.ENCHANTED_GOLDEN_APPLE);
        switch (q) {
            case 2 -> {
                Util.give(p, new ItemStack(Material.BREWING_STAND),
                        Util.splash(PotionType.STRONG_STRENGTH, 10),
                        Util.splash(PotionType.STRONG_SWIFTNESS, 10));
                say(npc, p, "Jó munka, ebből kijön valami. Itt a jutalmad.");
            }
            case 3 -> {
                Util.give(p, new ItemStack(Material.GOLDEN_APPLE, 128));
                say(npc, p, "Szép munka, ezek még jól jönnek. Itt a jutalmad.");
            }
            case 6 -> {
                Util.give(p, new ItemStack(Material.TOTEM_OF_UNDYING, 3), Util.mendingBook(),
                        new ItemStack(Material.WIND_CHARGE, 32));
                say(npc, p, "Szép volt, a szél már nem fúj ellenünk. Itt a jutalmad.");
            }
            case 7 -> {
                Util.give(p, new ItemStack(Material.NETHER_STAR));
                say(npc, p, "Ez az, a Nether is velünk van. Itt a jutalmad.");
            }
            case 8 -> {
                Util.give(p, notch.clone());
                say(npc, p, "Tiszta pénz. Itt a jutalmad.");
            }
            case 10 -> {
                s.stringNoCd = true;
                pl.applyPerms(p);
                say(npc, p, "Megvan minden a háborúhoz. Mostantól a /string parancsot várakozás nélkül használhatod.");
            }
            case 11 -> {
                Util.give(p, new ItemStack(Material.DIAMOND, 128));
                say(npc, p, "Kiverted őket a Bastionból. Itt a jutalmad.");
            }
            case 12 -> {
                Util.give(p, Util.ench(Material.CROSSBOW, Map.of(
                        Enchantment.QUICK_CHARGE, 3,
                        Enchantment.MULTISHOT, 1,
                        Enchantment.UNBREAKING, 3,
                        Enchantment.MENDING, 1)));
                say(npc, p, "Ezekkel megnyerjük a háborút. Itt a jutalmad.");
            }
            case 13 -> {
                Util.give(p, new ItemStack(Material.TOTEM_OF_UNDYING, 2),
                        new ItemStack(Material.EXPERIENCE_BOTTLE, 128));
                say(npc, p, "A kapitányok már nem jelentenek gondot. Itt a jutalmad.");
            }
            case 14 -> {
                Util.give(p, new ItemStack(Material.NETHERITE_INGOT, 4));
                say(npc, p, "A csempészút működik. Itt a jutalmad.");
            }
            case 15 -> {
                Util.give(p, Util.ench(Material.TRIDENT, Map.of(
                        Enchantment.IMPALING, 5,
                        Enchantment.LOYALTY, 3,
                        Enchantment.UNBREAKING, 3,
                        Enchantment.MENDING, 1)));
                say(npc, p, "A győzelem a miénk. Itt a jutalmad.");
            }
            case 16 -> {
                Util.give(p, new ItemStack(Material.GOLDEN_CARROT, 320), new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 2));
                say(npc, p, "Beindult a termelés. Itt a jutalmad.");
            }
            case 17 -> {
                Util.give(p, new ItemStack(Material.TOTEM_OF_UNDYING, 5));
                say(npc, p, "Ebből a gyógyszerből sosem elég. Itt a jutalmad.");
            }
            case 18 -> {
                Util.give(p, Util.enchBook(Enchantment.SWIFT_SNEAK, 3), new ItemStack(Material.EXPERIENCE_BOTTLE, 128));
                say(npc, p, "Most már nem lephet meg senki. Itt a jutalmad.");
            }
            case 19 -> {
                Util.give(p, new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 5));
                say(npc, p, "A tengeri útvonal a miénk. Itt a jutalmad.");
            }
            case 20 -> {
                Util.give(p, new ItemStack(Material.BEACON));
                say(npc, p, "Az erőd áll. Ez legyen a jelzőfényünk.");
            }
            case 21 -> {
                Util.give(p, new ItemStack(Material.DIAMOND, 128), new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 5));
                say(npc, p, "A tenger őrei már nem állnak az utunkban. Itt a jutalmad.");
            }
            case 22 -> {
                Util.give(p, new ItemStack(Material.DIAMOND_BLOCK, 8));
                say(npc, p, "A csend őre elhallgatott. Itt a jutalmad.");
            }
            case 23 -> {
                Util.give(p, new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 3), new ItemStack(Material.BREEZE_ROD, 64));
                say(npc, p, "A Wither is megbukott. Itt a jutalmad.");
            }
            case 25 -> {
                Util.give(p, new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 20));
                s.ecAccess = true;
                pl.applyPerms(p);
                say(npc, p, "Ez az utolsó adó. Mostantól az /ec paranccsal megnyithatod az ender chestedet.");
                Util.msg(p, "&a&lMinden küldetést teljesítettél!");
            }
            default -> { }
        }
        complete(s);
    }

    private void turnInFirst(Player p, PlayerState s, Npc npc) {
        ItemStack[] c = p.getInventory().getStorageContents();
        int slot = -1;
        int best = -1;
        for (int i = 0; i < c.length; i++) {
            ItemStack it = c[i];
            if (it == null || it.getType().isAir()) continue;
            if (!pl.tags().isFrom(it, p.getUniqueId()) || pl.tags().time(it) < s.startTime) continue;
            int sc = Tiers.score(it);
            if (sc > best) {
                best = sc;
                slot = i;
            }
        }
        if (slot < 0) {
            say(npc, p, "Nem látok nálad semmit, amit egy másik játékostól szereztél. Ölj meg valakit, és hozd el a legjobb cuccát.");
            return;
        }
        int tier = Tiers.tier(c[slot]);
        c[slot] = null;
        p.getInventory().setStorageContents(c);

        if (tier >= Tiers.RARE) {
            Util.give(p, new ItemStack(Material.DIAMOND, 32), new ItemStack(Material.ENCHANTED_GOLDEN_APPLE));
            say(npc, p, "Ez már dicséretes.");
        } else if (tier == Tiers.MEDIUM) {
            Util.give(p, new ItemStack(Material.DIAMOND, 15));
            say(npc, p, "Okés.");
        } else {
            Util.give(p, new ItemStack(Material.DIAMOND, 5));
            say(npc, p, "Hmm.");
            say(npc, p, "Egy óráig ne gyere hozzám új küldetésért.");
            s.cooldownUntil = System.currentTimeMillis() + HOUR;
        }
        complete(s);
    }

    private void turnInSzallito(Player p, PlayerState s, Npc npc) {
        Predicate<ItemStack> isBook = this::isBook;
        if (Util.count(p, isBook) < 1) {
            say(npc, p, "Hol a csomag? Nincs nálad.");
            return;
        }
        Util.remove(p, isBook, 1);
        if (s.q4Read) {
            Util.give(p, new ItemStack(Material.DIAMOND, 32),
                    new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 3));
            say(npc, p, "Elolvastad, látom rajtad. Nem szeretem az ilyet, de itt a jutalmad.");
        } else {
            Util.give(p, new ItemStack(Material.DIAMOND, 64));
            say(npc, p, "Tisztességes vagy, nem olvastad el. Itt a jutalmad.");
        }
        complete(s);
    }

    private Map<UUID, Integer> huntSlots(Player p, PlayerState s, ItemStack[] c) {
        long end = s.startTime + HOUR;
        Map<UUID, Integer> best = new HashMap<>();
        for (int i = 0; i < c.length; i++) {
            ItemStack it = c[i];
            if (it == null || it.getType().isAir()) continue;
            if (!pl.tags().isFrom(it, p.getUniqueId())) continue;
            long t = pl.tags().time(it);
            if (t < s.startTime || t > end) continue;
            UUID v = pl.tags().victim(it);
            if (v == null) continue;
            Integer prev = best.get(v);
            if (prev == null || Tiers.score(it) > Tiers.score(c[prev])) best.put(v, i);
        }
        return best;
    }

    private void turnInHunt(Player p, PlayerState s, Npc npc) {
        long now = System.currentTimeMillis();
        ItemStack[] c = p.getInventory().getStorageContents();
        Map<UUID, Integer> m = huntSlots(p, s, c);
        if (m.size() < 3) {
            if (now > s.startTime + HOUR) {
                s.startTime = now;
                say(npc, p, "Lejárt az óra. Adok még egyet, kezdd előlről.");
                pl.saveAll();
            } else {
                long min = (s.startTime + HOUR - now + 59_999L) / 60_000L;
                say(npc, p, "Még csak " + m.size() + " különböző játékostól van nálad tárgy. Maradt " + min + " perc.");
            }
            return;
        }
        List<Map.Entry<UUID, Integer>> es = new ArrayList<>(m.entrySet());
        es.sort((a, b) -> Integer.compare(Tiers.score(c[b.getValue()]), Tiers.score(c[a.getValue()])));
        for (int i = 0; i < 3; i++) c[es.get(i).getValue()] = null;
        p.getInventory().setStorageContents(c);

        Util.give(p, Util.ench(Material.DIAMOND_SWORD, Map.of(
                Enchantment.FIRE_ASPECT, 2,
                Enchantment.SHARPNESS, 5,
                Enchantment.UNBREAKING, 3)));
        say(npc, p, "Mindhárom megvan. Ez a kard a tiéd.");
        complete(s);
    }

    /** A raid küldetések (5. és 24.) vége: minden hullámot kivédett. */
    public void raidDone(Player p, int quest) {
        PlayerState s = pl.state(p.getUniqueId());
        if (s.active != quest) return;
        if (quest == 5) {
            Map<Enchantment, Integer> e = Map.of(
                    Enchantment.PROTECTION, 4,
                    Enchantment.UNBREAKING, 3,
                    Enchantment.MENDING, 1);
            Util.give(p,
                    Util.ench(Material.DIAMOND_HELMET, e),
                    Util.ench(Material.DIAMOND_CHESTPLATE, e),
                    Util.ench(Material.DIAMOND_LEGGINGS, e),
                    Util.ench(Material.DIAMOND_BOOTS, e));
            say(Npc.DROG, p, "Megvédted a tanyát! Itt a jutalmad.");
        } else if (quest == 24) {
            Util.give(p, new ItemStack(Material.DRAGON_HEAD), new ItemStack(Material.NETHER_STAR, 2));
            say(Npc.DROG, p, "Mind a tíz hullámot kivédted, még a páncélosokat is! Itt a jutalmad.");
        }
        complete(s);
    }

    // ------------------------------------------------------------------ /quest

    public void show(Player p) {
        PlayerState s = pl.state(p.getUniqueId());
        Util.msg(p, "&6&m      &r &e&lKüldetés &6&m      ");
        if (s.introPhase != 3) {
            Util.msg(p, "&7Jelenleg nincs küldetésed.");
            return;
        }
        if (s.active == 0) {
            if (s.completed >= COUNT) {
                Util.msg(p, "&aMinden küldetést teljesítettél.");
                return;
            }
            Util.msg(p, "&7Nincs aktív küldetésed. Új küldetésért menj a Dílerhez (jobb klikk).");
            long left = s.cooldownUntil - System.currentTimeMillis();
            if (left > 0) Util.msg(p, "&7Még &f" + ((left + 59_999L) / 60_000L) + " &7percet várnod kell.");
            return;
        }
        int q = s.active;
        Util.msg(p, "&e" + q + ". küldetés: &f" + name(q));
        for (String l : lines(q)) Util.msg(p, "&7 » &f" + l);
        Npc t = turnIn(q);
        if (t != null) Util.msg(p, "&7 » &eLeadás: &f" + t.display + " &7(" + coords(t) + ")");

        for (Req r : reqs(q)) {
            int have = Math.min(Util.count(p, r.test()), r.amount());
            Util.msg(p, "&7 - " + r.label() + ": &f" + have + "&7/&f" + r.amount());
        }
        int kn = killsNeeded(q);
        if (kn > 0) {
            Util.msg(p, "&7 - Ölések: &f" + Math.min(s.kills, kn) + "&7/&f" + kn);
        }
        if (q == 1) {
            int n = 0;
            for (ItemStack it : p.getInventory().getStorageContents()) {
                if (it != null && !it.getType().isAir() && pl.tags().isFrom(it, p.getUniqueId())
                        && pl.tags().time(it) >= s.startTime) n++;
            }
            Util.msg(p, "&7 - Megölt játékostól szerzett tárgyak nálad: &f" + n);
        } else if (q == 5 || q == 24) {
            if (pl.raids().isActive(p.getUniqueId())) {
                Util.msg(p, "&7 - Hullám: &f" + pl.raids().wave(p.getUniqueId()) + "&7/&f" + RaidManager.totalWaves(q));
            } else {
                Util.msg(p, "&7 - A raid nem fut. Jobb klikk a Dílerre az indításhoz.");
            }
        } else if (q == 9) {
            long left = s.startTime + HOUR - System.currentTimeMillis();
            Map<UUID, Integer> m = huntSlots(p, s, p.getInventory().getStorageContents());
            Util.msg(p, "&7 - Különböző játékosoktól tárgy: &f" + m.size() + "&7/&f3");
            if (left > 0) {
                Util.msg(p, "&7 - Hátralévő idő: &f" + ((left + 59_999L) / 60_000L) + " &7perc");
            } else {
                Util.msg(p, "&7 - &cLejárt az óra. Jobb klikk a Dílerre az újrakezdéshez.");
            }
        }
    }
}
