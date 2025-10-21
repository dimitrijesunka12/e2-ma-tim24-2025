package rs.ac.uns.ftn.mobileapp.utils;

import rs.ac.uns.ftn.mobileapp.R;

/**
 * Helper klasa za rad sa Badge sistemom.
 * Određuje tip bedža (bronza/srebro/zlato) na osnovu broja rešenih specijalnih zadataka.
 *
 * Pragovi:
 * - Bronza: 1-15 zadataka
 * - Srebro: 16-30 zadataka
 * - Zlato: 31+ zadataka
 *
 * Maksimalan broj zadataka po misiji: 46
 * (5 kupovina + 10 boss + 10 easy + 6 hard + 1 no unresolved + 14 poruka)
 */
public class BadgeHelper {

    // Pragovi za bedževe
    public static final int BRONZE_MIN = 1;
    public static final int BRONZE_MAX = 15;
    public static final int SILVER_MIN = 16;
    public static final int SILVER_MAX = 30;
    public static final int GOLD_MIN = 31;

    // Maksimalan broj zadataka
    public static final int MAX_TASKS = 46;

    /**
     * Vraća drawable ID za bedž na osnovu broja zadataka
     *
     * @param tasksCompleted Broj rešenih specijalnih zadataka
     * @return R.drawable ID za odgovarajući bedž
     */
    public static int getBadgeDrawable(int tasksCompleted) {
        if (tasksCompleted >= GOLD_MIN) {
            return R.drawable.gold_badge;
        } else if (tasksCompleted >= SILVER_MIN) {
            return R.drawable.silver_badge;
        } else if (tasksCompleted >= BRONZE_MIN) {
            return R.drawable.bronze_badge;
        } else {
            // Ako nema nijedan zadatak (ne bi trebalo da se desi)
            return R.drawable.bronze_badge;
        }
    }

    /**
     * Vraća naziv tipa bedža
     *
     * @param tasksCompleted Broj rešenih specijalnih zadataka
     * @return "Bronza", "Srebro", ili "Zlato"
     */
    public static String getBadgeType(int tasksCompleted) {
        if (tasksCompleted >= GOLD_MIN) {
            return "Zlato";
        } else if (tasksCompleted >= SILVER_MIN) {
            return "Srebro";
        } else {
            return "Bronza";
        }
    }

    /**
     * Vraća tekstualni opis bedža sa brojem zadataka
     *
     * @param tasksCompleted Broj rešenih specijalnih zadataka
     * @return String kao "Zlatni bedž - 35/46 zadataka"
     */
    public static String getBadgeDescription(int tasksCompleted) {
        String type = getBadgeType(tasksCompleted);
        return type + " bedž - " + tasksCompleted + "/" + MAX_TASKS + " zadataka";
    }

    /**
     * Vraća procenat ispunjenih zadataka
     *
     * @param tasksCompleted Broj rešenih specijalnih zadataka
     * @return Procenat (0-100)
     */
    public static int getCompletionPercentage(int tasksCompleted) {
        return (int) ((tasksCompleted / (float) MAX_TASKS) * 100);
    }

    /**
     * Proverava da li je broj zadataka validna vrednost
     *
     * @param tasksCompleted Broj zadataka
     * @return true ako je validan (1-46)
     */
    public static boolean isValidTaskCount(int tasksCompleted) {
        return tasksCompleted >= BRONZE_MIN && tasksCompleted <= MAX_TASKS;
    }
}
