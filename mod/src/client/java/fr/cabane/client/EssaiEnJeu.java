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
			String[] prep = {"grade " + moi + " fondateur", "give @a diamond_sword", "give @a bread 12", "give @a iron_ingot 40", "xp add @a 23 levels", "effect give @a hunger 6 60 true", "damage @a 5", "execute as @a run sethome Cabane", "execute as @a run sethome Mine"};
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
			s.getServer().runCommand("damage @a 1000 minecraft:generic");
			c.waitTicks(60);
			if (!c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("minecraft:overworld")) throw new AssertionError("pas revenu de l'arène");
			if (c.computeOnClient(m -> m.player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT)) != avant) throw new AssertionError("objets perdus");
			c.takeScreenshot("retour");
		}
	}
}
