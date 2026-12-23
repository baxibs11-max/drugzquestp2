package hu.drugz.quests;

public class PlayerState {
    /** 0 = az 1 órás időzítő fut, 1 = megkérdezte, válaszra vár, 2 = "nem" után 10 perc várakozás, 3 = lezárult */
    public volatile int introPhase = 0;
    public long onlineSeconds = 0;
    public long retrySeconds = 0;

    /** Teljesített küldetések száma (0-25) */
    public int completed = 0;
    /** Aktív küldetés sorszáma, 0 ha nincs */
    public volatile int active = 0;
    public long startTime = 0;
    public long cooldownUntil = 0;

    public volatile boolean q4Prompted = false;
    public volatile boolean q4Answered = false;
    public boolean q4Read = false;

    public boolean stringNoCd = false;
    /** A 25. küldetés jutalma: /ec parancs */
    public boolean ecAccess = false;
    /** Ölések száma az aktív ölős küldetéshez (11, 21, 22, 23) */
    public int kills = 0;
}
