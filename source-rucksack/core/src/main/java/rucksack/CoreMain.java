package rucksack;

/** Austauschbarer Kern. Der Rucksack selbst liegt im festen Teil (Mixins); hier koennen spaeter Werte per Update geaendert werden. */
public final class CoreMain {
    private CoreMain() {
    }

    public static void init() {
        System.out.println("[Rucksack Plus] Kern gestartet.");
    }
}
