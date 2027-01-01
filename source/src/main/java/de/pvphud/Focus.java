package de.pvphud;
/** Kampf-Modus: blendet im Kampf alles aus, was man gerade nicht braucht. */
final class Focus { static final String[] NAMES = {"AUS", "Im Kampf", "Immer"}; static boolean on() { int m = Config.get().focus; return m == 2 || m == 1 && (Fight.attacked() || Arena.running && Arena.view != null && Arena.view.mode().fight()); } }
