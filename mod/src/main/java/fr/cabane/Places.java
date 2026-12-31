package fr.cabane;

/** Écrit par constructions/exporter.py : ne pas modifier à la main. */
final class Places {
	record Place(String nom, String page, int x, int y, int z, int a) {}

	static final Place ARRIVEE = new Place("", "", 0, 1, 24, 180);
	/** Personnage, nom, page ouverte : « genre/nom ». */
	static final Place[] PNJ = {new Place("marchande/Rosalie", "boutique", -12, -3, 79, 180), new Place("forgeron/Bertil", "quetes", -4, -3, 92, 180), new Place("capitaine/Capitaine Aldric", "duels", -50, 15, -61, -90), new Place("mage/Ozwin", "cryptes", 26, 5, -73, 0), new Place("mage/Le Passeur", "lieux", -81, 4, 18, -90)};
	/** Endroits où entrer ouvre une page ; le dernier nombre est le rayon. */
	static final Place[] COINS = {new Place("Partir en survie", "aventure", -95, 9, 13, 3), new Place("Les boss", "boss", -97, 9, 22, 3), new Place("Les Cryptes", "cryptes", -90, 9, 7, 3), new Place("Lieux publics", "lieux", -92, 9, 30, 3), new Place("Entrée des Cryptes", "cryptes", 22, 6, -78, 3), new Place("L'arène du boss", "boss", 80, 0, -22, 4), new Place("Duels", "duels", 64, -7, 56, 5)};
	static final Place[] LIEUX = {new Place("marche", "", -8, -3, 83, 200), new Place("chateau", "", -43, 15, -52, 90), new Place("cryptes", "", 21, 5, -70, 180), new Place("boss", "", 77, -2, -9, 180), new Place("arene", "", 52, -8, 44, 0), new Place("portails", "", -78, 4, 20, 90)};
	/** Cryptes : retour dans chaque salle, nids à casser, points d'apparition par salle. */
	static final int[][] RETOURS = {{0, 1, 12}, {0, -6, -26}, {22, -6, -36}, {42, -12, -62}, {14, -18, -74}};
	static final int[][] NIDS = {{-6, -6, -40}, {6, -6, -42}, {7, -6, -32}};
	static final int[][][] APPARITIONS = {{{-3, 1, 0}, {3, 1, 0}, {0, 1, -4}, {-3, 1, -9}, {3, 1, -9}}, {{-5, -6, -38}, {4, -6, -40}, {0, -6, -44}}, {{24, -6, -36}, {33, -6, -36}, {42, -6, -36}}, {{42, -12, -76}, {37, -12, -73}, {47, -12, -73}}, {{-6, -18, -74}, {1, -18, -70}, {1, -18, -78}, {-3, -18, -69}, {-3, -18, -79}}};
}
