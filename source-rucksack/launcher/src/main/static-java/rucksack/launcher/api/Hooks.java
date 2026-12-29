package rucksack.launcher.api;

/** Hier meldet sich der Kern an. Ohne Kern bleibt das Spiel einfach unveraendert. */
public final class Hooks {
    public static volatile Api api;
    public static volatile ClientApi client;

    private Hooks() {
    }
}
