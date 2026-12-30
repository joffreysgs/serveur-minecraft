package fr.cabane;

public enum Grade {
	FONDATEUR("Fondateur", "#d5573f", "#ffffff"), ADMIN("Admin", "#8d6cc0", "#ffffff"), MODO("Modo", "#6fc3d8", "#14252b"),
	BATISSEUR("Bâtisseur", "#b97a1f", "#ffffff"), HABITUE("Habitué", "#5d8a3a", "#ffffff"), JOUEUR("Joueur", "#6b5a48", "#f6ead2");

	public final String nom, fond, encre;

	Grade(String nom, String fond, String encre) { this.nom = nom; this.fond = fond; this.encre = encre; }

	boolean equipe() { return ordinal() <= MODO.ordinal(); }

	static Grade lire(String s) {
		for (Grade g : values()) if (g.name().equalsIgnoreCase(s) || g.nom.equalsIgnoreCase(s)) return g;
		return null;
	}
}
