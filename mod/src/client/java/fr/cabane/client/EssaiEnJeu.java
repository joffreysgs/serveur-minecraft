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
			essaiSpawn(c, s, moi);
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

	/** L'île du spawn et sa zone sûre. */
	private static void essaiSpawn(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		c.runOnClient(m -> m.player.connection.sendCommand("creerspawn oui"));
		c.waitTicks(100);
		s.getConnection().waitForChunksRender();
		c.takeScreenshot("spawn-arrivee");
		double[] ile = c.computeOnClient(m -> new double[] {Math.floor(m.player.getX()), Math.floor(m.player.getY()) - 1, Math.floor(m.player.getZ()) - 7});
		int x = (int) ile[0], y = (int) ile[1], z = (int) ile[2];
		if (y < 140) throw new AssertionError("pas sur l'île : " + y);
		s.getServer().runCommand("effect clear " + moi);
		s.getServer().runCommand("effect give " + moi + " instant_health 1 4");
		c.waitTicks(5);
		s.getServer().runCommand("damage " + moi + " 8 minecraft:player_attack");
		s.getServer().runCommand("setblock " + (x + 8) + " " + (y + 1) + " " + z + " minecraft:stone");
		s.getServer().runCommand("summon minecraft:tnt " + (x + 9) + " " + (y + 1) + " " + z + " {fuse:1}");
		s.getServer().runCommand("summon minecraft:zombie " + (x + 12) + " " + (y + 1) + " " + z);
		s.getServer().runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			p.gameMode.destroyBlock(new net.minecraft.core.BlockPos(x + 9, y, z));
		});
		c.waitTicks(40);
		s.getServer().runOnServer(m -> {
			var l = m.overworld();
			if (l.getBlockState(new net.minecraft.core.BlockPos(x + 9, y, z)).isAir()) throw new AssertionError("bloc du spawn cassé");
			if (!l.getBlockState(new net.minecraft.core.BlockPos(x + 8, y + 1, z)).isAir()) throw new AssertionError("bloc posé au spawn");
			if (!l.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, m.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(40)).isEmpty()) throw new AssertionError("monstre au spawn");
		});
		if (c.computeOnClient(m -> m.player.getHealth()) < 20) throw new AssertionError("blessé en zone sûre");
		// Photos depuis les airs et devant chaque endroit.
		s.getServer().runCommand("gamemode spectator " + moi);
		int[][] vues = {{70, 45, 70, 0, 0, 0}, {-60, 30, 55, 0, 5, 0}, {18, 6, 7, 31, 3, 7}, {-16, 6, 10, -30, 3, 10}, {4, 8, 12, 4, 2, 31}, {8, 7, -14, 22, 6, -28}, {-14, 7, -10, -25, 7, -24}, {0, 5, -10, 0, 4, -25}};
		String[] noms = {"ile-1", "ile-2", "boutique", "portails", "arene", "donjon", "boss", "cabane"};
		for (int i = 0; i < noms.length; i++) {
			int[] v = vues[i];
			s.getServer().runCommand("tp " + moi + " " + (x + v[0]) + " " + (y + v[1]) + " " + (z + v[2]) + " facing " + (x + v[3]) + " " + (y + v[4]) + " " + (z + v[5]));
			c.waitTicks(10);
			s.getConnection().waitForChunksRender();
			c.waitTicks(10);
			c.takeScreenshot("spawn-" + noms[i]);
		}
		s.getServer().runCommand("gamemode survival " + moi);
		// Entrer dans la boutique ouvre la boutique.
		s.getServer().runCommand("tp " + moi + " " + (x + 31) + " " + (y + 1) + " " + (z + 6));
		c.waitForScreen(EcranMenu.class);
		c.setScreen(() -> null);
		// Sauter de l'île ne blesse pas, et le socle ramène en haut.
		s.getServer().runCommand("tp " + moi + " " + (x + 50) + " " + y + " " + z);
		c.waitTicks(200);
		if (c.computeOnClient(m -> m.player.getHealth()) < 20) throw new AssertionError("blessé en sautant de l'île");
		c.takeScreenshot("spawn-en-bas");
		s.getServer().runOnServer(m -> {
			var p = new net.minecraft.core.BlockPos.MutableBlockPos(x, y - 30, z);
			while (m.overworld().getBlockState(p).isAir()) p.move(0, -1, 0);
			m.getCommands().performPrefixedCommand(m.createCommandSourceStack(), "tp " + moi + " " + (x + .5) + " " + (p.getY() + 1) + " " + (z + .5));
		});
		c.waitTicks(60);
		if (c.computeOnClient(m -> m.player.getY()) < y - 5) throw new AssertionError("le socle ne remonte pas");
		// Dehors, on est de nouveau vulnérable.
		s.getServer().runCommand("spreadplayers " + (x + 120) + " " + z + " 0 1 false " + moi);
		c.waitTicks(40);
		s.getServer().runCommand("damage " + moi + " 4 minecraft:generic");
		c.waitTicks(10);
		if (c.computeOnClient(m -> m.player.getHealth()) >= 20) throw new AssertionError("invincible hors de la zone");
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
