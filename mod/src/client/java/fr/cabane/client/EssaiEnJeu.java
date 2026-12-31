package fr.cabane.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import com.mojang.blaze3d.platform.InputConstants;

/** Joue une vraie partie et photographie chaque écran. Ne tourne que dans les essais. */
public final class EssaiEnJeu implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(m -> m.options.guiScale().set(2));
		try (TestSingleplayerContext s = c.worldBuilder().create()) {
			s.getConnection().waitForChunksRender();
			String moi = c.computeOnClient(m -> m.getGameProfile().name());
			String[] prep = {"grade " + moi + " fondateur", "give @a diamond_sword", "give @a bread 12", "give @a iron_ingot 40", "xp add @a 23 levels", "effect give @a hunger 6 60 true", "damage " + moi + " 5", "execute as @a run sethome Cabane", "execute as @a run sethome Mine"};
			for (String p : prep) s.getServer().runCommand(p);
			c.waitFor(m -> CabaneClient.hud != null);
			c.waitTicks(20);
			c.runOnClient(m -> m.player.connection.sendCommand("setwarp spawn"));
			c.waitTicks(60);
			c.takeScreenshot("jeu");
			c.getInput().holdKey(InputConstants.KEY_TAB);
			c.waitTicks(5);
			c.takeScreenshot("joueurs");
			c.getInput().releaseKey(InputConstants.KEY_TAB);
			for (String page : new String[] {"menu", "boutique", "quetes", "duels", "boss", "parcelles", "grades", "regles", "lieux", "amis"}) {
				c.runOnClient(m -> CabaneClient.envoyer("ouvrir " + page));
				c.waitForScreen(EcranMenu.class);
				c.waitTicks(15);
				c.takeScreenshot("page-" + page);
			}
			c.setScreen(() -> null);
			c.runOnClient(m -> m.player.connection.sendCommand("ff " + moi));
			c.waitForScreen(EcranModeration.class);
			c.waitTicks(5);
			c.takeScreenshot("moderation");
			c.setScreen(() -> null);
			// Un boss complet : on y va, on tombe, et tout doit être rendu.
			int avant = c.computeOnClient(m -> m.player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT));
			c.runOnClient(m -> m.player.connection.sendCommand("boss"));
			c.waitTicks(47 * 20);
			s.getConnection().waitForChunksRender();
			c.waitTicks(80);
			c.takeScreenshot("boss");
			if (!c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("cabane:arenes")) throw new AssertionError("pas dans l'arène");
			s.getServer().runCommand("damage " + moi + " 1000 minecraft:generic");
			c.waitTicks(60);
			if (!c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("minecraft:overworld")) throw new AssertionError("pas revenu de l'arène");
			if (c.computeOnClient(m -> m.player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT)) != avant) throw new AssertionError("objets perdus");
			c.takeScreenshot("retour");
			// La victoire : retour, pièces et butin.
			s.getServer().runOnServer(m -> appeler("Boss", "vider", null, null));
			c.runOnClient(m -> m.player.connection.sendCommand("boss"));
			c.waitTicks(48 * 20);
			s.getServer().runCommand("execute in cabane:arenes run kill @e[tag=cabane_boss]");
			c.waitTicks(60);
			if (compter(c, net.minecraft.world.item.Items.DIAMOND) < 3) throw new AssertionError("pas de butin");
			if (!c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("minecraft:overworld")) throw new AssertionError("pas revenu après la victoire");
			c.takeScreenshot("victoire");
			// L'inventaire mis de côté pendant un duel revient à l'identique.
			s.getServer().runOnServer(m -> appeler("Arene", "entrer", m.getPlayerList().getPlayers().get(0), true));
			c.waitTicks(20);
			if (compter(c, net.minecraft.world.item.Items.IRON_INGOT) != 0) throw new AssertionError("inventaire non vidé");
			s.getServer().runOnServer(m -> appeler("Arene", "sortir", m.getPlayerList().getPlayers().get(0), null));
			c.waitTicks(20);
			if (compter(c, net.minecraft.world.item.Items.IRON_INGOT) != avant || compter(c, net.minecraft.world.item.Items.DIAMOND_SWORD) != 1) throw new AssertionError("inventaire du duel perdu");
		}
	}

	private static int compter(ClientGameTestContext c, net.minecraft.world.item.Item i) { return c.computeOnClient(m -> m.player.getInventory().countItem(i)); }

	/** Le code du serveur n'est pas public : l'essai l'appelle par son nom. */
	private static void appeler(String classe, String methode, Object joueur, Object option) {
		try {
			for (var m : Class.forName("fr.cabane." + classe).getDeclaredMethods()) {
				if (!m.getName().equals(methode)) continue;
				m.setAccessible(true);
				Object[] tous = {joueur, option};
				m.invoke(null, java.util.Arrays.copyOf(tous, m.getParameterCount()));
				return;
			}
			throw new AssertionError(classe + "." + methode + " introuvable");
		} catch (ReflectiveOperationException e) { throw new AssertionError(e); }
	}
}
