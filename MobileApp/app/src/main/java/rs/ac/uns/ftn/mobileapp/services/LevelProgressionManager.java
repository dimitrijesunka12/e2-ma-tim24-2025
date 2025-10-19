package rs.ac.uns.ftn.mobileapp.services;

import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.models.User;

/**
 * Manager za sistem napredovanja kroz nivoe.
 * Implementira sve formule za XP, PP i level up mehaniku.
 */
public class LevelProgressionManager {

    // Bazne XP vrednosti za težinu zadataka (nivo 1)
    private static final int[] BASE_DIFFICULTY_XP = {1, 3, 7, 20}; // VERY_EASY, EASY, HARD, EXTREMELY_HARD

    // Bazne XP vrednosti za bitnost zadataka (nivo 1)
    private static final int[] BASE_IMPORTANCE_XP = {1, 3, 10, 100}; // NORMAL, IMPORTANT, EXTREMELY_IMPORTANT, SPECIAL

    // Titule po nivoima
    private static final String[] TITLES = {
        "Početnik",    // Nivo 1
        "Učenik",      // Nivo 2
        "Veštak",      // Nivo 3
        "Ratnik",      // Nivo 4
        "Majstor",     // Nivo 5
        "Veteran",     // Nivo 6
        "Šampion",     // Nivo 7
        "Legenda",     // Nivo 8
        "Besmrtnik"    // Nivo 9+
    };

    /**
     * Kalkuliše koliko XP je potrebno za dostizanje sledećeg nivoa.
     * Formula: XP_prethodnog * 2 + XP_prethodnog / 2, zaokruženo na prvu narednu stotinu
     *
     * @param currentLevel Trenutni nivo korisnika
     * @return XP potreban za sledeći nivo
     */
    public static int calculateXpForNextLevel(int currentLevel) {
        if (currentLevel == 1) {
            return 50; // Prvi nivo zahteva 200 XP
        }

        // Rekurzivno računamo XP za prethodni nivo
        int prevLevelXp = calculateXpForNextLevel(currentLevel - 1);

        // Formula: prevXP * 2 + prevXP / 2
        int rawXp = prevLevelXp * 2 + prevLevelXp / 2;
        return rawXp;
        // Zaokruživanje na prvu narednu stotinu
        //
        //
        //  return roundToNextHundred(rawXp);
    }

    /**
     * Kalkuliše PP (Power Points) za dati nivo.
     * Nivo 1 = 0 PP (dobija se tek na nivou 2)
     * Nivo 2 = 40 PP
     * Formula: prevPP + prevPP * 3/4, zaokruženo
     *
     * @param level Nivo korisnika
     * @return PP za taj nivo
     */
    public static int calculatePowerPoints(int level) {
        if (level == 1) {
            return 0; // Nivo 1 nema PP
        }
        if (level == 2) {
            return 40; // Prvi put dobija 40 PP
        }

        // Rekurzivno računamo PP za prethodni nivo
        int prevPP = calculatePowerPoints(level - 1);

        // Formula: prevPP + prevPP * 3/4
        return Math.round(prevPP + prevPP * 0.75f);
    }

    /**
     * Vraća titulu za dati nivo.
     *
     * @param level Nivo korisnika
     * @return Naziv titule
     */
    public static String getTitleForLevel(int level) {
        if (level <= 0) {
            return TITLES[0];
        }
        if (level >= TITLES.length) {
            return TITLES[TITLES.length - 1]; // Nivo 9+ = "Besmrtnik"
        }
        return TITLES[level - 1];
    }

    /**
     * Vraća dinamički XP za težinu zadatka na osnovu nivoa korisnika.
     * Formula: prevXP + prevXP / 2, zaokruženo
     *
     * @param difficulty Težina zadatka
     * @param userLevel Nivo korisnika
     * @return XP za tu težinu na tom nivou
     */
    public static int getDifficultyXp(TaskDifficulty difficulty, int userLevel) {
        int baseIndex = difficulty.ordinal(); // 0=VERY_EASY, 1=EASY, 2=HARD, 3=EXTREMELY_HARD
        int baseXp = BASE_DIFFICULTY_XP[baseIndex];

        return calculateScaledXp(baseXp, userLevel);
    }

    /**
     * Vraća dinamički XP za bitnost zadatka na osnovu nivoa korisnika.
     * Formula: prevXP + prevXP / 2, zaokruženo
     *
     * @param importance Bitnost zadatka
     * @param userLevel Nivo korisnika
     * @return XP za tu bitnost na tom nivou
     */
    public static int getImportanceXp(TaskImportance importance, int userLevel) {
        int baseIndex = importance.ordinal(); // 0=NORMAL, 1=IMPORTANT, 2=EXTREMELY_IMPORTANT, 3=SPECIAL
        int baseXp = BASE_IMPORTANCE_XP[baseIndex];

        return calculateScaledXp(baseXp, userLevel);
    }

    /**
     * Skalira XP vrednost sa nivoima korisnika.
     *
     * @param baseXp Bazna XP vrednost (nivo 1)
     * @param userLevel Nivo korisnika
     * @return Skalirana XP vrednost
     */
    private static int calculateScaledXp(int baseXp, int userLevel) {
        if (userLevel == 1) {
            return baseXp;
        }

        // Rekurzivno računamo XP za prethodni nivo
        int prevXp = calculateScaledXp(baseXp, userLevel - 1);

        // Formula: prevXP + prevXP / 2
        return Math.round(prevXp + prevXp / 2.0f);
    }

    /**
     * Provera i obrada level up-a korisnika.
     * Ako korisnik ima dovoljno XP, prelazi na sledeći nivo.
     *
     * @param user Korisnik čiji nivo treba proveriti
     * @return Ažurirani korisnik (može biti isti objekat ako nije bilo level up-a)
     */
    public static User checkAndProcessLevelUp(User user) {
        // Provera da li je vreme za level up
        while (user.getCurrentLevelXp() >= user.getXpRequiredForNextLevel()) {
            // Prebaci višak XP-a na sledeći nivo
            int excessXp = user.getCurrentLevelXp() - user.getXpRequiredForNextLevel();

            // Povećaj nivo
            user.setLevel(user.getLevel() + 1);

            // Ažuriraj titulu
            user.setTitle(getTitleForLevel(user.getLevel()));

            // Ažuriraj PP
            user.setPowerPoints(calculatePowerPoints(user.getLevel()));

            // Reset trenutnog XP-a i postavi višak
            user.setCurrentLevelXp(excessXp);

            // Izračunaj novi XP potreban za sledeći nivo
            user.setXpRequiredForNextLevel(calculateXpForNextLevel(user.getLevel()));
        }

        return user;
    }

    /**
     * Zaokružuje broj na prvu narednu stotinu.
     * Primer: 450 -> 500, 501 -> 600, 1234 -> 1300
     *
     * @param value Vrednost koja se zaokružuje
     * @return Zaokružena vrednost
     */
    private static int roundToNextHundred(int value) {
        return ((value + 99) / 100) * 100;
    }

    /**
     * Kalkuliša ukupan XP za zadatak na osnovu težine, bitnosti i nivoa korisnika.
     *
     * @param difficulty Težina zadatka
     * @param importance Bitnost zadatka
     * @param userLevel Nivo korisnika
     * @return Ukupan XP za taj zadatak
     */
    public static int calculateTaskXp(TaskDifficulty difficulty, TaskImportance importance, int userLevel) {
        int difficultyXp = getDifficultyXp(difficulty, userLevel);
        int importanceXp = getImportanceXp(importance, userLevel);
        return difficultyXp + importanceXp;
    }
}
