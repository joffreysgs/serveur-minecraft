package fr.cabane.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import com.mojang.blaze3d.platform.InputConstants;
import fr.cabane.Coffres;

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
			for (String page : new String[] {"menu", "boutique", "quetes", "duels", "boss", "parcelles", "metier0", "metier5", "troc", "grades", "regles", "lieux", "amis"}) {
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
			// La taille par défaut de Minecraft, puis une fenêtre presque carrée : tout doit rester lisible.
			s.getServer().runCommand("effect give " + moi + " luck 60 0");
			s.getServer().runCommand("effect give " + moi + " unluck 60 0");
			for (int[] t : new int[][] {{854, 480}, {1024, 768}}) {
				c.getInput().resizeWindow(t[0], t[1]);
				c.waitTicks(5);
				c.takeScreenshot("petit-moderation-" + t[0]);
				for (String page : new String[] {"menu", "metier0", "boutique", "quetes"}) {
					c.runOnClient(m -> CabaneClient.envoyer("ouvrir " + page));
					c.waitForScreen(EcranMenu.class);
					c.waitTicks(10);
					c.takeScreenshot("petit-" + page + "-" + t[0]);
				}
				c.setScreen(() -> null);
				c.waitTicks(5);
				c.takeScreenshot("petit-jeu-" + t[0]);
				c.runOnClient(m -> m.player.connection.sendCommand("ff " + moi));
				c.waitForScreen(EcranModeration.class);
			}
			c.getInput().resizeWindow(1280, 720);
			c.setScreen(() -> null);
			// Xray : des minerais enfermés dans la pierre, vus depuis le spectateur, puis retour exactement au point de départ.
			for (String x : new String[] {"tp " + moi + " 40.5 -57 0.5 -90 0", "fill 48 -60 -8 60 -48 8 stone", "fill 52 -56 -3 53 -55 -2 diamond_ore", "fill 54 -57 3 54 -55 3 cabane:minerai_ambrine", "setblock 51 -53 1 deepslate_gold_ore", "setblock 40 -58 0 stone"}) s.getServer().runCommand(x);
			c.waitTicks(10);
			c.runOnClient(m -> m.player.connection.sendCommand("xray"));
			c.waitTicks(30);
			verifier(c.computeOnClient(m -> m.player.isSpectator()) && c.computeOnClient(m -> VueXray.blocs.length) == 12, "xray : " + c.computeOnClient(m -> VueXray.blocs.length) + " minerais au lieu de 12");
			c.takeScreenshot("xray");
			s.getServer().runCommand("tp " + moi + " 52 -50 0");
			c.waitTicks(10);
			c.runOnClient(m -> m.player.connection.sendCommand("xray"));
			c.waitTicks(30);
			verifier(c.computeOnClient(m -> !m.player.isSpectator() && VueXray.blocs.length == 0 && m.player.distanceToSqr(40.5, -57, .5) < 1), "le xray ne ramène pas au départ");
			essaiTri(c, s, moi);
			essaiSpawn(c, s, moi);
			essaiCombat(c, s, moi);
			essaiCryptes(c, s, moi, "facile", "cabane:brut_ambrine", 8);
			essaiCryptes(c, s, moi, "cauchemar", "cabane:brut_astrium", 3);
			essaiMetiers(c, s, moi);
			// Un boss complet : on y va, on tombe, et tout doit être rendu.
			int avant = c.computeOnClient(m -> m.player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT));
			c.runOnClient(m -> m.player.connection.sendCommand("boss"));
			c.waitTicks(47 * 20);
			s.getServer().runCommand("effect give " + moi + " resistance 120 4 true");
			s.getConnection().waitForChunksRender();
			c.waitTicks(80);
			c.takeScreenshot("boss");
			if (!c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("cabane:arenes")) throw new AssertionError("pas dans l'arène");
			s.getServer().runCommand("effect clear " + moi);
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
			// L'équipement prêté est bien celui annoncé.
			for (String[] kit : new String[][] {{"chevalier", "iron_sword"}, {"archer", "bow"}, {"berserker", "diamond_axe"}}) {
				s.getServer().runOnServer(m -> { m.getPlayerList().getPlayers().get(0).getInventory().clearContent(); appeler("Duels", "equiper", moi, kit[0]); });
				c.waitTicks(10);
				verifier(compter(c, it(kit[1])) == 1 && compter(c, it("golden_apple")) > 0 && !c.computeOnClient(m -> m.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS)).isEmpty(), "équipement du duel " + kit[0]);
			}
			s.getServer().runOnServer(m -> appeler("Arene", "sortir", m.getPlayerList().getPlayers().get(0), null));
			c.waitTicks(20);
			if (compter(c, net.minecraft.world.item.Items.IRON_INGOT) != avant || compter(c, net.minecraft.world.item.Items.DIAMOND_SWORD) != 1) throw new AssertionError("inventaire du duel perdu");
		}
	}

	private static void verifier(boolean ok, String quoi) { if (!ok) throw new AssertionError(quoi); }

	private static net.minecraft.world.item.Item it(String id) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)); }

	/** Minerais, équipement, machines et pouvoirs. */
	private static void essaiMinerais(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		var srv = s.getServer();
		niveaux(srv, 100_000);
		srv.runCommand("clear " + moi);
		srv.runCommand("time set noon");
		srv.runCommand("fill 2 -60 5 14 -58 5 minecraft:stone");
		int x = 2;
		for (String b : new String[] {"minerai_ambrine", "minerai_ambrine_profond", "minerai_givrine", "minerai_braisite", "minerai_astrium", "broyeur[facing=north]", "forge[facing=north]"}) srv.runCommand("setblock " + (x += 1) + " -59 5 cabane:" + b);
		int z = 0;
		for (String m : new String[] {"ambrine", "givrine", "braisite", "astrium"}) {
			z++;
			srv.runCommand("summon armor_stand " + (1 - z * 2) + ".5 -60 5.5 {Rotation:[180f,0f],ShowArms:1b,equipment:{head:{id:'cabane:casque_" + m + "'},chest:{id:'cabane:" + (m.equals("astrium") ? "plastron_aile" : "plastron_" + m) + "'},legs:{id:'cabane:jambieres_" + m + "'},feet:{id:'cabane:bottes_" + m + "'},mainhand:{id:'cabane:epee_" + m + "'}}}");
			srv.runCommand("give " + moi + " cabane:marteau_" + m);
			srv.runCommand("give " + moi + " cabane:lingot_" + m);
		}
		srv.runCommand("tp " + moi + " 1 -60 -1 facing 1 -58.5 5");
		c.waitTicks(40);
		c.takeScreenshot("minerais-monde");
		srv.runCommand("tp " + moi + " 5.5 -60 1.5 facing 5.5 -59 5");
		c.waitTicks(10);
		c.takeScreenshot("minerais-pres");
		// Tous les objets des quatre métaux, comme dans l'onglet du mod.
		for (String[] q : new String[][] {{"epee", "pioche", "hache", "pelle", "marteau", "lingot", "brut"}, {"casque", "plastron", "jambieres", "bottes", "minerai"}}) {
			srv.runCommand("clear " + moi);
			for (String o : q) for (String m : new String[] {"ambrine", "givrine", "braisite", "astrium"}) srv.runCommand("give " + moi + " cabane:" + o + "_" + m);
			if (q.length == 5) for (String o : new String[] {"plastron_aile", "minerai_ambrine_profond", "broyeur", "forge"}) srv.runCommand("give " + moi + " cabane:" + o);
			c.waitTicks(5);
			c.getInput().pressKey(o -> o.keyInventory);
			c.waitTicks(5);
			c.takeScreenshot("objets-" + q[0]);
			c.setScreen(() -> null);
		}
		for (String m : new String[] {"givrine", "astrium"}) {
			for (String[] q : new String[][] {{"head", "casque"}, {"chest", "plastron"}, {"legs", "jambieres"}, {"feet", "bottes"}}) srv.runCommand("item replace entity " + moi + " armor." + q[0] + " with cabane:" + q[1] + "_" + m);
			c.runOnClient(k -> k.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
			c.waitTicks(10);
			c.takeScreenshot("armure-" + m);
			c.runOnClient(k -> k.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		}
		srv.runCommand("clear " + moi);

		// Broyeur : 10 bruts et 2 charbons donnent 20 lingots.
		srv.runCommand("give " + moi + " cabane:brut_ambrine 10");
		srv.runCommand("give " + moi + " minecraft:raw_iron 3");
		srv.runCommand("give " + moi + " minecraft:coal 5");
		srv.runCommand("tp " + moi + " 8.5 -60 2.5 facing 8.5 -58.5 5");
		c.waitTicks(10);
		srv.runOnServer(m -> cliquer(m, 8));
		c.waitForScreen(EcranMenu.class);
		c.waitTicks(5);
		c.takeScreenshot("minerais-broyeur");
		c.runOnClient(m -> CabaneClient.envoyer("broyer cabane:brut_ambrine 2304"));
		c.waitTicks(10);
		verifier(compter(c, it("cabane:lingot_ambrine")) == 20 && compter(c, it("cabane:brut_ambrine")) == 0 && compter(c, net.minecraft.world.item.Items.COAL) == 3, "broyeur");
		c.setScreen(() -> null);

		// Forge : améliorer, ajouter les élytres, puis tout récupérer à l'identique.
		srv.runCommand("clear " + moi);
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:plastron_braisite[minecraft:enchantments={'minecraft:protection':4},minecraft:damage=50]");
		srv.runCommand("give " + moi + " cabane:lingot_astrium 14");
		srv.runCommand("give " + moi + " minecraft:elytra[minecraft:enchantments={'minecraft:unbreaking':3},minecraft:damage=7]");
		c.waitTicks(10);
		srv.runOnServer(m -> cliquer(m, 9));
		c.waitForScreen(EcranMenu.class);
		c.waitTicks(5);
		c.takeScreenshot("minerais-forge");
		c.runOnClient(m -> CabaneClient.envoyer("forger ameliorer"));
		c.waitTicks(10);
		verifier(compter(c, it("cabane:plastron_astrium")) == 1 && compter(c, it("cabane:lingot_astrium")) == 8, "amélioration");
		c.takeScreenshot("minerais-forge-2");
		c.runOnClient(m -> CabaneClient.envoyer("forger ailer"));
		c.waitTicks(10);
		verifier(compter(c, it("cabane:plastron_aile")) == 1 && compter(c, net.minecraft.world.item.Items.ELYTRA) == 0 && compter(c, it("cabane:lingot_astrium")) == 5, "plastron ailé");
		c.runOnClient(m -> CabaneClient.envoyer("forger separer"));
		c.waitTicks(10);
		srv.runOnServer(m -> {
			var inv = m.getPlayerList().getPlayers().get(0).getInventory();
			boolean ailes = false, plastron = false;
			for (int i = 0; i < 36; i++) {
				var o = inv.getItem(i);
				if (o.is(net.minecraft.world.item.Items.ELYTRA)) ailes = o.getDamageValue() == 7 && o.isEnchanted();
				if (o.is(it("cabane:plastron_astrium"))) plastron = o.isEnchanted();
			}
			verifier(ailes, "élytres rendues sans leurs enchantements ou leur usure");
			verifier(plastron, "enchantement du plastron perdu");
		});
		c.setScreen(() -> null);

		// Marteau en braisite : neuf blocs d'un coup, et le minerai de fer sort en lingots.
		srv.runCommand("clear " + moi);
		srv.runCommand("fill 20 -60 20 24 -56 24 minecraft:stone");
		srv.runCommand("setblock 22 -58 20 minecraft:iron_ore");
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:marteau_braisite");
		srv.runCommand("tp " + moi + " 22.5 -60 17.5 facing 22.5 -58.5 20");
		c.waitTicks(10);
		srv.runOnServer(m -> {
			m.getPlayerList().getPlayers().get(0).gameMode.destroyBlock(new net.minecraft.core.BlockPos(22, -58, 20));
			int trous = 0;
			for (int a = 20; a <= 24; a++) for (int b = -60; b <= -56; b++) if (m.overworld().getBlockState(new net.minecraft.core.BlockPos(a, b, 20)).isAir()) trous++;
			verifier(trous == 9, "le marteau a cassé " + trous + " blocs");
			verifier(!m.overworld().getBlockState(new net.minecraft.core.BlockPos(22, -58, 21)).isAir(), "le marteau casse derrière");
		});
		srv.runCommand("tp " + moi + " 22.5 -60 19.5");
		c.waitTicks(40);
		verifier(compter(c, net.minecraft.world.item.Items.IRON_INGOT) == 1, "la braisite ne fond pas le minerai");

		// Pouvoirs portés.
		srv.runCommand("fill 30 -61 30 40 -61 40 minecraft:water");
		srv.runCommand("item replace entity " + moi + " armor.feet with cabane:bottes_givrine");
		srv.runCommand("item replace entity " + moi + " armor.chest with cabane:plastron_braisite");
		srv.runCommand("item replace entity " + moi + " armor.head with cabane:casque_astrium");
		srv.runCommand("item replace entity " + moi + " armor.legs with cabane:jambieres_ambrine");
		srv.runCommand("tp " + moi + " 29.5 -60 35.5 -90 10");
		c.waitTicks(30);
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			verifier(m.overworld().getBlockState(new net.minecraft.core.BlockPos(30, -61, 35)).is(net.minecraft.world.level.block.Blocks.FROSTED_ICE), "l'eau ne gèle pas");
			verifier(p.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE) && p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION) && p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "pouvoirs d'armure absents");
		});
		c.takeScreenshot("minerais-glace");
		// Double saut : on monte plus haut qu'un saut normal.
		srv.runCommand("item replace entity " + moi + " armor.feet with cabane:bottes_astrium");
		srv.runCommand("tp " + moi + " 45.5 -60 45.5");
		c.waitTicks(20);
		double sol = c.computeOnClient(m -> m.player.getY()), haut = sol;
		c.getInput().holdKeyFor(o -> o.keyJump, 2);
		c.waitTicks(4);
		c.getInput().holdKeyFor(o -> o.keyJump, 2);
		for (int i = 0; i < 12; i++) { c.waitTicks(1); haut = Math.max(haut, c.computeOnClient(m -> m.player.getY())); }
		verifier(haut - sol > 1.7, "double saut trop bas : " + (haut - sol));
		srv.runCommand("clear " + moi);
		srv.runCommand("give " + moi + " diamond_sword");
		srv.runCommand("give " + moi + " bread 12");
		srv.runCommand("give " + moi + " iron_ingot 40");
		srv.runCommand("tp " + moi + " 0.5 -60 0.5");
		c.waitTicks(20);
	}

	/** Créatures, armes en main, sticks, crafts et spawner à âme. */
	private static void essaiNouveau(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		var srv = s.getServer();
		srv.runCommand("time set noon");
		srv.runCommand("difficulty normal");
		srv.runCommand("gamerule minecraft:spawn_mobs false");
		String[][] rangs = {{"garde", "araignee", "spectre", "marchande", "forgeron", "capitaine", "mage"}, {"seigneur", "gardien", "reine", "bete", "roi_os"}};
		for (int k = 0; k < 2; k++) {
			int z = 400 + 60 * k, pas = k == 0 ? 3 : 6;
			for (int i = 0; i < rangs[k].length; i++) srv.runCommand("summon cabane:" + rangs[k][i] + " " + (400 + i * pas) + " -60 " + z + " {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
			srv.runCommand("tp " + moi + " " + (400 + (rangs[k].length - 1) * pas / 2) + " -59 " + (z - (k == 0 ? 9 : 14)) + " 0 " + (k == 0 ? 6 : -4));
			srv.runCommand("clear " + moi);
			c.waitTicks(40);
			c.takeScreenshot(k == 0 ? "nouveau-habitants" : "nouveau-boss");
		}
		srv.runCommand("kill @e[type=!player]");
		srv.runCommand("tp " + moi + " 500 -60 500 0 -5");
		for (String a : new String[] {"epee_seve", "epee_hiver", "epee_volcan", "epee_etoile", "hache_magma", "marteau_racines", "arc_blizzard", "baton_celeste", "stick_vitesse", "stick_soin", "stick_god", "epee_ambrine", "epee_astrium", "pioche_ambrine", "pioche_braisite", "hache_givrine", "pelle_astrium", "marteau_givrine", "marteau_braisite"}) {
			srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:" + a);
			c.waitTicks(12);
			c.takeScreenshot("main-" + a);
			if (!a.equals("epee_hiver") && !a.equals("arc_blizzard") && !a.equals("stick_god") && !a.equals("pioche_ambrine") && !a.equals("hache_givrine") && !a.equals("marteau_braisite")) continue;
			c.runOnClient(m -> m.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
			c.waitTicks(5);
			c.takeScreenshot("dehors-" + a);
			c.runOnClient(m -> m.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		}
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:epee_volcan");
		for (int i = 0; i < 2; i++) c.runOnClient(m -> Reglages.changer());
		verifier(Reglages.armes() == 40, "réglage de taille : " + Reglages.armes());
		c.waitTicks(12);
		c.takeScreenshot("main-petite");
		for (int i = 0; i < 3; i++) c.runOnClient(m -> Reglages.changer());
		srv.runCommand("clear " + moi);
		for (String a : new String[] {"seve", "os_calcine", "poussiere_etoile", "cristal_araignee", "flamme_spectre", "plaque_garde", "eclat_gele", "coeur_bete", "plume_reine", "ame_seigneur", "manche_runique", "coeur_magma", "lanterne", "spawner", "foreuse", "attrape_etoiles", "pousse_ancienne", "epee_seve", "epee_volcan", "stick_force", "stick_gel", "stick_god"}) srv.runCommand("give " + moi + " cabane:" + a);
		c.waitTicks(5);
		c.getInput().pressKey(o -> o.keyInventory);
		c.waitTicks(10);
		c.takeScreenshot("nouveau-sac");
		c.setScreen(() -> null);
		int z = 503;
		for (String b : new String[] {"spawner", "foreuse", "attrape_etoiles", "pousse_ancienne", "souche"}) srv.runCommand("setblock " + (494 + 2 * (z++ - 503)) + " -60 505 cabane:" + b);
		c.waitTicks(15);
		c.takeScreenshot("nouveau-machines");
		// Un stick donne son effet et se recharge.
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:stick_vitesse");
		c.waitTicks(5);
		c.getInput().pressKey(o -> o.keyUse);
		c.waitTicks(10);
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			verifier(p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "le stick de vitesse ne donne rien");
			verifier(p.getCooldowns().isOnCooldown(p.getMainHandItem()), "le stick ne se recharge pas");
		});
		// Le bâton céleste touche de loin.
		srv.runCommand("summon pig 500 -60 512 {NoAI:1b,Tags:['cible']}");
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:baton_celeste");
		srv.runCommand("tp " + moi + " 500 -60 500 0 4");
		c.waitTicks(70);
		c.getInput().pressKey(o -> o.keyUse);
		c.waitTicks(3);
		c.takeScreenshot("nouveau-trait");
		srv.runOnServer(m -> verifier(m.overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, m.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(20), e -> e.entityTags().contains("cible") && e.getHealth() < 10).size() == 1, "le trait ne touche pas"));
		srv.runCommand("kill @e[type=pig]");
		// Une âme dans un spawner : les monstres arrivent.
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:lanterne[minecraft:custom_data={ame:'minecraft:zombie'}]");
		c.waitTicks(5);
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			var pos = new net.minecraft.core.BlockPos(494, -60, 505);
			net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, p.level(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
		});
		c.waitTicks(20 * 8);
		c.takeScreenshot("nouveau-ferme");
		srv.runOnServer(m -> verifier(!m.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, m.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(20), e -> e.entityTags().contains("cabane_ferme")).isEmpty(), "le spawner à âme ne donne rien"));
		srv.runCommand("setblock 494 -60 505 minecraft:air");
		srv.runCommand("kill @e[type=zombie]");
		srv.runCommand("clear " + moi);
		srv.runCommand("effect clear " + moi);
		srv.runCommand("effect give " + moi + " instant_health 1 4");
		srv.runCommand("tp " + moi + " 0.5 -60 0.5");
		c.waitTicks(20);
	}

	private static void cliquer(net.minecraft.server.MinecraftServer m, int x) {
		var p = m.getPlayerList().getPlayers().get(0);
		var pos = new net.minecraft.core.BlockPos(x, -59, 5);
		var vise = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.NORTH, pos, false);
		p.level().getBlockState(pos).useWithoutItem(p.level(), p, vise);
	}

	private static net.minecraft.world.Container coffre(net.minecraft.server.MinecraftServer m, int x) { return (net.minecraft.world.Container) m.overworld().getBlockEntity(new net.minecraft.core.BlockPos(x, -60, 604)); }

	private static net.minecraft.world.item.ItemStack use(String id, int usure) {
		var o = new net.minecraft.world.item.ItemStack(it("cabane:" + id));
		o.setDamageValue(usure);
		return o;
	}

	private static void essaiTri(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		var srv = s.getServer();
		srv.runCommand("gamemode survival " + moi);
		for (int cas = 0; cas < 6; cas++) {
			int k = cas;
			boolean nous = k >= 2;
			srv.runCommand("clear " + moi);
			srv.runCommand("tp " + moi + " 608.5 -60 601.5 0 26");
			c.waitTicks(40);
			srv.runCommand("setblock 608 -60 604 minecraft:air");
			srv.runCommand("setblock 608 -60 604 " + (nous ? "cabane:coffre_astrium[facing=north]" : "minecraft:barrel"));
			c.waitTicks(10);
			srv.runOnServer(m -> {
				var b = coffre(m, 608);
				b.setItem(0, use("epee_braisite", 365)); b.setItem(1, use("casque_givrine", 30)); b.setItem(2, use("pioche_astrium", 0)); b.setItem(3, use("pelle_astrium", 0));
				b.setItem(4, new net.minecraft.world.item.ItemStack(it("cabane:lingot_ambrine"), 64));
				b.setItem(nous ? 53 : 26, new net.minecraft.world.item.ItemStack(it("cabane:lingot_astrium"), 5));
				if (k >= 4) for (int i = 54; i < 59; i++) b.setItem(i, use("rune", 700 * (i - 53)));
			});
			c.waitTicks(10);
			c.getInput().pressKey(o -> o.keyUse);
			c.waitTicks(15);
			if (k % 2 == 1) c.getInput().setCursorPos(30, 700);
			c.waitTicks(5);
			for (int r = 0; r < 2; r++) {
				c.getInput().pressKey(InputConstants.KEY_R);
				c.waitTicks(30);
				int rr = r;
				srv.runOnServer(m -> {
					var b = coffre(m, 608);
					System.out.println("TRI cas " + k + " fois " + rr + " main " + m.getPlayerList().getPlayers().get(0).containerMenu.getCarried() + " : " + java.util.stream.IntStream.range(0, b.getContainerSize()).filter(i -> !b.getItem(i).isEmpty()).mapToObj(i -> i + " " + b.getItem(i)).toList());
				});
			}
			c.takeScreenshot("tri-" + k);
			c.runOnClient(m -> m.player.closeContainer());
			c.getInput().setCursorPos(640, 360);
			c.waitTicks(10);
		}
		throw new AssertionError("fin de la comparaison");
	}

	/** Les coffres à runes : vrai clic, recharge, réparation, sauvegarde, entonnoir et casse. */
	private static void essaiCoffres(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		var srv = s.getServer();
		var sortes = Coffres.Sorte.values();
		// Les durées annoncées : une pioche d'astrium presque cassée, toutes les runes pleines au départ.
		int[] minutes = {60, 40, 30, 20};
		for (var q : sortes) {
			var l = new java.util.ArrayList<>(java.util.Collections.nCopies(q.total(), net.minecraft.world.item.ItemStack.EMPTY));
			l.set(3, use("pioche_astrium", 2599));
			l.set(4, use("stick_god", 5));
			for (int i = q.cases(); i < q.total(); i++) l.set(i, use("rune", 0));
			var cible = new net.minecraft.world.inventory.SimpleContainerData(1);
			cible.set(0, -1);
			long t = 0, d;
			while (Coffres.abime(l.get(3)) && (d = Coffres.pas(l, q, cible, Long.MAX_VALUE)) > 0) t += d;
			verifier(!l.get(3).isDamaged() && Math.abs(t - minutes[q.ordinal()] * 60L) <= 60 && l.get(4).getDamageValue() == 5, q + " répare en " + t + " s");
		}
		srv.runCommand("clear " + moi);
		srv.runCommand("time set noon");
		srv.runCommand("tp " + moi + " 605.5 -60 599.5 0 14");
		c.waitTicks(20);
		for (var q : sortes) srv.runCommand("setblock " + (602 + 2 * q.ordinal()) + " -60 604 cabane:" + q.id + "[facing=north]");
		srv.runOnServer(m -> { for (var q : sortes) for (int i = 0; i < q.runes; i++) coffre(m, 602 + 2 * q.ordinal()).setItem(q.cases() + i, use("rune", i % 3 == 1 ? Coffres.VIDE : 0)); });
		c.waitTicks(30);
		c.takeScreenshot("coffres-monde");
		for (var q : sortes) {
			int x = 602 + 2 * q.ordinal();
			srv.runCommand("tp " + moi + " " + x + ".5 -60 601.5 0 26");
			srv.runOnServer(m -> {
				var k = coffre(m, x);
				k.setItem(0, use("epee_braisite", 365));
				k.setItem(1, use("casque_givrine", 30));
				k.setItem(2, use("pioche_astrium", 1180));
				k.setItem(4, new net.minecraft.world.item.ItemStack(it("cabane:lingot_ambrine"), 64));
				k.setItem(q.cases() - 1, new net.minecraft.world.item.ItemStack(it("cabane:lingot_astrium"), 5));
				for (int i = 0; i < q.runes; i++) k.setItem(q.cases() + i, i == 0 || i == 4 ? net.minecraft.world.item.ItemStack.EMPTY : use("rune", 1080 * i));
			});
			c.waitTicks(10);
			c.getInput().pressKey(o -> o.keyUse);
			c.waitForScreen(EcranCoffre.class);
			c.waitTicks(10);
			c.takeScreenshot("coffre-attend-" + q.ordinal());
			// Une rune posée répare aussitôt l'objet le plus abîmé, et lui seul.
			srv.runOnServer(m -> coffre(m, x).setItem(q.cases(), use("rune", 0)));
			c.waitFor(m -> m.gui.screen() instanceof EcranCoffre e && e.soignee >= 0);
			c.waitTicks(3);
			c.takeScreenshot("coffre-repare-" + q.ordinal());
			srv.runOnServer(m -> {
				var k = coffre(m, x);
				verifier(k.getItem(2).getDamageValue() == 930 && k.getItem(0).getDamageValue() == 365 && k.getItem(q.cases()).getDamageValue() > 3400, q + " : réparation " + k.getItem(2).getDamageValue() + ", rune " + k.getItem(q.cases()).getDamageValue());
			});
			// L'écran fermé côté joueur seulement : le serveur garde le couvercle levé, le temps d'une photo.
			c.setScreen(() -> null);
			c.waitTicks(10);
			c.takeScreenshot("coffre-ouvert-" + q.ordinal());
			c.runOnClient(m -> m.player.closeContainer());
			c.waitTicks(20);
			srv.runOnServer(m -> verifier(m.overworld().getBlockState(new net.minecraft.core.BlockPos(x, -60, 604)).toString().contains("couvercle=0"), q + " reste ouvert"));
		}
		// Le coffre d'astrium, dix minutes plus tard : la pioche est neuve, l'épée attend la prochaine rune.
		c.getInput().pressKey(o -> o.keyUse);
		c.waitForScreen(EcranCoffre.class);
		srv.runOnServer(m -> {
			try {
				var tout = Class.forName("fr.cabane.Donnees").getDeclaredField("tout");
				tout.setAccessible(true);
				var allume = tout.get(null).getClass().getDeclaredField("allume");
				allume.setAccessible(true);
				allume.setLong(tout.get(null), allume.getLong(tout.get(null)) + 600);
			} catch (ReflectiveOperationException e) { throw new AssertionError(e); }
		});
		c.waitTicks(30);
		c.takeScreenshot("coffre-plus-tard");
		c.getInput().resizeWindow(854, 480);
		c.waitTicks(5);
		c.takeScreenshot("petit-coffre");
		c.getInput().resizeWindow(1280, 720);
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			var k = coffre(m, 608);
			verifier(k.getItem(2).getDamageValue() == 0 && k.getItem(0).getDamageValue() == 365, "dix minutes après : pioche " + k.getItem(2).getDamageValue() + ", épée " + k.getItem(0).getDamageValue());
			// Maj-clic : la rune va dans la case libre, le reste dans le coffre ; rien d'autre n'entre dans une case à rune.
			p.getInventory().setItem(9, use("rune", 1800));
			p.getInventory().setItem(10, use("pelle_astrium", 0));
			for (int i = 59; i < 61; i++) p.containerMenu.clicked(i, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, p);
			verifier(k.getItem(58).is(it("cabane:rune")) && k.getItem(3).is(it("cabane:pelle_astrium")) && p.getInventory().getItem(9).isEmpty() && !p.containerMenu.getSlot(54).mayPlace(use("pelle_astrium", 0)), "maj-clic");
			// Enregistré puis relu : tout y est, charge des runes comprise.
			var e = m.overworld().getBlockEntity(new net.minecraft.core.BlockPos(608, -60, 604));
			var relu = (net.minecraft.world.Container) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(e.getBlockPos(), e.getBlockState(), e.saveWithFullMetadata(m.registryAccess()), m.registryAccess());
			for (int i = 0; i < 59; i++) verifier(net.minecraft.world.item.ItemStack.matches(k.getItem(i), relu.getItem(i)), "case " + i + " perdue à l'enregistrement");
		});
		// La touche de tri d'Inventory Profiles range les cases, et laisse les runes à leur place.
		c.getInput().pressKey(InputConstants.KEY_R);
		c.waitTicks(40);
		c.takeScreenshot("coffre-trie");
		srv.runOnServer(m -> {
			var k = coffre(m, 608);
			String cases = java.util.stream.IntStream.range(0, 59).filter(i -> !k.getItem(i).isEmpty()).mapToObj(i -> i + " " + k.getItem(i)).toList().toString();
			verifier(k.getItem(53).isEmpty() && m.getPlayerList().getPlayers().get(0).containerMenu.getCarried().isEmpty() && java.util.stream.IntStream.range(0, 59).allMatch(i -> k.getItem(i).is(it("cabane:rune")) == i >= 54), "tri : " + cases);
		});
		c.runOnClient(m -> m.player.closeContainer());
		// Un entonnoir remplit les cases ordinaires, jamais celles des runes.
		srv.runOnServer(m -> { for (int i = 27; i < 31; i++) coffre(m, 602).setItem(i, net.minecraft.world.item.ItemStack.EMPTY); });
		srv.runCommand("setblock 602 -59 604 minecraft:hopper[facing=down]{Items:[{Slot:0b,id:'cabane:rune',count:1}]}");
		c.waitTicks(40);
		srv.runOnServer(m -> verifier(coffre(m, 602).getItem(3).is(it("cabane:rune")) && coffre(m, 602).getItem(27).isEmpty(), "entonnoir"));
		// Cassé, il rend le coffre et tout ce qu'il contient.
		srv.runCommand("setblock 608 -60 604 minecraft:air destroy");
		c.waitTicks(5);
		srv.runOnServer(m -> {
			var tombe = new java.util.HashMap<String, Integer>();
			for (var o : m.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, m.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(12))) tombe.merge(o.getItem().getItem().toString(), o.getItem().getCount(), Integer::sum);
			verifier(tombe.equals(java.util.Map.of("cabane:coffre_astrium", 1, "cabane:rune", 5, "cabane:pioche_astrium", 1, "cabane:pelle_astrium", 1, "cabane:epee_braisite", 1, "cabane:casque_givrine", 1, "cabane:lingot_ambrine", 64, "cabane:lingot_astrium", 5)), "coffre cassé : " + tombe);
		});
		srv.runCommand("kill @e[type=item]");
		srv.runCommand("fill 600 -60 604 610 -59 604 minecraft:air");
		srv.runCommand("kill @e[type=item]");
		srv.runCommand("clear " + moi);
		srv.runCommand("tp " + moi + " 0.5 -60 0.5");
		c.waitTicks(20);
	}

	/** Donne la même expérience à tous les métiers. */
	private static void niveaux(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext srv, int xp) {
		srv.runOnServer(m -> {
			try {
				var de = Class.forName("fr.cabane.Donnees").getDeclaredMethod("de", net.minecraft.server.level.ServerPlayer.class);
				de.setAccessible(true);
				Object j = de.invoke(null, m.getPlayerList().getPlayers().get(0));
				var champ = j.getClass().getDeclaredField("metiers");
				champ.setAccessible(true);
				@SuppressWarnings("unchecked") var carte = (java.util.Map<String, Integer>) champ.get(j);
				for (String n : new String[] {"Mineur", "Bûcheron", "Fermier", "Chasseur", "Forgeron", "Runiste"}) carte.put(n, xp);
			} catch (ReflectiveOperationException e) { throw new AssertionError(e); }
		});
	}

	private static void essaiMetiers(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		var srv = s.getServer();
		srv.runCommand("fill 200 -60 200 230 -40 230 minecraft:air");
		srv.runCommand("tp " + moi + " 215.5 -60 205.5");
		c.waitTicks(20);
		// Une maison en bois ne tombe pas, un arbre si, et il se replante.
		srv.runCommand("fill 204 -60 210 204 -56 210 minecraft:oak_log");
		srv.runCommand("fill 212 -60 210 212 -55 210 minecraft:oak_log");
		srv.runCommand("fill 211 -56 209 213 -54 211 minecraft:oak_leaves keep");
		// Filon de six minerais, champ de 7 x 7.
		srv.runCommand("fill 220 -60 210 222 -59 210 minecraft:coal_ore");
		srv.runCommand("fill 204 -61 218 210 -61 224 minecraft:farmland[moisture=7]");
		srv.runCommand("fill 204 -60 218 210 -60 224 minecraft:wheat[age=7]");
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with minecraft:diamond_axe");
		c.waitTicks(5);
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			var l = m.overworld();
			p.gameMode.destroyBlock(new net.minecraft.core.BlockPos(204, -60, 210));
			verifier(!l.getBlockState(new net.minecraft.core.BlockPos(204, -58, 210)).isAir(), "une construction en bois est tombée");
			p.gameMode.destroyBlock(new net.minecraft.core.BlockPos(212, -60, 210));
			verifier(l.getBlockState(new net.minecraft.core.BlockPos(212, -56, 210)).isAir(), "l'arbre ne tombe pas");
			verifier(l.getBlockState(new net.minecraft.core.BlockPos(212, -60, 210)).is(net.minecraft.tags.BlockTags.SAPLINGS), "l'arbre ne se replante pas");
		});
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with minecraft:diamond_hoe");
		c.waitTicks(5);
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			var pos = new net.minecraft.core.BlockPos(207, -60, 221);
			net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, p.level(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
			for (int a = 204; a <= 210; a++) for (int b = 218; b <= 224; b++) {
				var e = m.overworld().getBlockState(new net.minecraft.core.BlockPos(a, -60, b));
				verifier(e.is(net.minecraft.world.level.block.Blocks.WHEAT) && !((net.minecraft.world.level.block.CropBlock) e.getBlock()).isMaxAge(e), "champ mal récolté en " + a + " " + b);
			}
		});
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with minecraft:diamond_pickaxe");
		c.getInput().holdKey(o -> o.keyShift);
		c.waitTicks(10);
		srv.runOnServer(m -> {
			m.getPlayerList().getPlayers().get(0).gameMode.destroyBlock(new net.minecraft.core.BlockPos(220, -60, 210));
			verifier(m.overworld().getBlockState(new net.minecraft.core.BlockPos(222, -59, 210)).isAir(), "le filon ne se casse pas");
		});
		c.getInput().releaseKey(o -> o.keyShift);
		c.waitTicks(20 * 25);
		srv.runOnServer(m -> verifier(m.overworld().getBlockState(new net.minecraft.core.BlockPos(212, -60, 210)).is(net.minecraft.tags.BlockTags.LOGS), "la pousse n'a pas grandi"));
		c.takeScreenshot("metiers-champ");
		srv.runCommand("clear " + moi);
		srv.runCommand("give " + moi + " iron_ingot 40");
		srv.runCommand("give " + moi + " diamond_sword");
		c.waitTicks(10);
	}

	/** Le combat de la 1.7. */
	private static void essaiCombat(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		var srv = s.getServer();
		srv.runCommand("fill 300 -60 300 312 -50 312 minecraft:air");
		srv.runCommand("tp " + moi + " 305.5 -60 303.5 0 0");
		srv.runCommand("effect clear " + moi);
		srv.runCommand("effect give " + moi + " instant_health 1 4");
		srv.runCommand("summon pig 305.5 -60 306.5 {NoAI:1b,Health:100f,attributes:[{id:'minecraft:max_health',base:100d}]}");
		srv.runCommand("item replace entity " + moi + " weapon.offhand with minecraft:air");
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with minecraft:diamond_sword");
		c.waitTicks(20);
		// Deux coups rapprochés, puis deux de hache : chacun à pleine puissance. 8 pour l'épée en diamant, 7 pour la hache.
		float vie = 100;
		for (String[] arme : new String[][] {{"diamond_sword", "8"}, {"diamond_axe", "7"}}) {
			srv.runCommand("item replace entity " + moi + " weapon.mainhand with minecraft:" + arme[0]);
			c.waitTicks(2);
			for (int i = 0; i < 2; i++) {
				srv.runOnServer(m -> m.getPlayerList().getPlayers().get(0).attack(cochon(m)));
				vie -= Float.parseFloat(arme[1]);
				float attendu = vie;
				srv.runOnServer(m -> verifier(Math.abs(cochon(m).getHealth() - attendu) < .01, arme[0] + " : reste " + cochon(m).getHealth() + " au lieu de " + attendu));
				c.waitTicks(11);
			}
		}
		// Parade : la moitié des dégâts, dans la main droite.
		srv.runCommand("item replace entity " + moi + " weapon.mainhand with cabane:epee_givrine");
		c.waitTicks(5);
		c.getInput().holdKey(o -> o.keyUse);
		c.waitTicks(10);
		verifier(c.computeOnClient(m -> m.player.isUsingItem() && m.player.isBlocking()), "l'épée ne pare pas");
		c.takeScreenshot("combat-parade");
		c.runOnClient(m -> m.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		c.waitTicks(5);
		c.takeScreenshot("combat-parade-face");
		c.runOnClient(m -> m.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		srv.runOnServer(m -> m.getPlayerList().getPlayers().get(0).setHealth(20));
		srv.runCommand("damage " + moi + " 9 minecraft:player_attack");
		srv.runOnServer(m -> { float v = m.getPlayerList().getPlayers().get(0).getHealth(); verifier(v > 14.9 && v < 16.1, "parade : reste " + v); });
		c.getInput().releaseKey(o -> o.keyUse);
		// Avec un bouclier en main gauche, c'est lui qui se lève.
		srv.runCommand("item replace entity " + moi + " weapon.offhand with minecraft:shield");
		c.waitTicks(5);
		c.getInput().holdKey(o -> o.keyUse);
		c.waitTicks(10);
		verifier(c.computeOnClient(m -> m.player.isUsingItem() && m.player.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND), "le bouclier ne se lève plus");
		c.getInput().releaseKey(o -> o.keyUse);
		srv.runCommand("item replace entity " + moi + " weapon.offhand with minecraft:air");
		c.waitTicks(12);
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			p.setOnGround(false);
			p.setDeltaMovement(0, -.2, 0);
			p.knockback(.4, 1, 0, p.damageSources().generic(), 1);
			verifier(Math.abs(p.getDeltaMovement().y - .3) < .001 && Math.abs(p.getDeltaMovement().x + .4) < .001, "recul en l'air : " + p.getDeltaMovement());
			p.setDeltaMovement(0, 0, 0);
		});
		// Une boule de neige compte comme un coup.
		srv.runCommand("execute at " + moi + " run summon minecraft:snowball ~ ~4 ~ {Motion:[0d,-0.6d,0d]}");
		c.waitTicks(12);
		srv.runOnServer(m -> { var d = m.getPlayerList().getPlayers().get(0).getLastDamageSource(); verifier(d != null && d.getMsgId().equals("thrown"), "la boule de neige ne touche pas : " + d); });
		srv.runCommand("kill @e[type=pig]");
		srv.runCommand("clear " + moi);
		srv.runCommand("give " + moi + " iron_ingot 40");
		srv.runCommand("give " + moi + " diamond_sword");
		srv.runCommand("effect give " + moi + " instant_health 1 4");
		c.waitTicks(10);
	}

	private static net.minecraft.world.entity.LivingEntity cochon(net.minecraft.server.MinecraftServer m) {
		return m.overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, m.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(8), e -> !(e instanceof net.minecraft.server.level.ServerPlayer)).get(0);
	}

	/** Une Crypte entière, salle par salle, jusqu'au butin. */
	private static void essaiCryptes(ClientGameTestContext c, TestSingleplayerContext s, String moi, String niveau, String metal, int combien) {
		var srv = s.getServer();
		boolean dur = niveau.equals("cauchemar");
		int fer = compter(c, net.minecraft.world.item.Items.IRON_INGOT);
		c.runOnClient(m -> CabaneClient.envoyer("ouvrir cryptes"));
		c.waitForScreen(EcranMenu.class);
		c.waitTicks(5);
		c.runOnClient(m -> CabaneClient.envoyer("crypte " + niveau));
		c.waitTicks(30);
		c.takeScreenshot("cryptes-menu-" + niveau);
		c.runOnClient(m -> CabaneClient.envoyer("crypte partir"));
		c.setScreen(() -> null);
		c.waitTicks(80);
		s.getConnection().waitForChunksRender();
		srv.runCommand("effect give " + moi + " resistance 600 4 true");
		c.waitTicks(80);
		c.takeScreenshot("cryptes-1-hall-" + niveau);
		// Le joueur entre dans la salle, on la photographie, on la vide, la grille doit s'ouvrir.
		ouvrir(c, srv, 0, 64, -16);
		// Aucun couloir ne donne sur le vide : depuis chaque case où l'on marche, un sol, et un bloc avant de sortir.
		srv.runOnServer(m -> {
			var l = m.getPlayerList().getPlayers().get(0).level();
			var file = new java.util.ArrayDeque<net.minecraft.core.BlockPos>();
			var vus = new java.util.HashSet<net.minecraft.core.BlockPos>();
			for (int[] d : new int[][] {{0, 1, 12}, {0, -6, -26}, {22, -6, -36}, {42, -12, -62}, {14, -18, -74}}) file.add(new net.minecraft.core.BlockPos(d[0], 63 + d[1], 5000 + d[2]));
			while (!file.isEmpty()) {
				var q = file.poll();
				if (!vus.add(q) || !l.getBlockState(q).isAir()) continue;
				verifier(q.getX() > -21 && q.getX() < 58 && q.getZ() > 4908 && q.getZ() < 5017 && q.getY() > 41 && q.getY() < 77, "les Cryptes ont un trou près de " + q);
				for (var f : net.minecraft.core.Direction.values()) file.add(q.relative(f));
			}
		});
		aller(c, s, moi, .5, 57, -27.5, 180);
		c.waitTicks(130);
		c.takeScreenshot("cryptes-2-nid-" + niveau);
		// De vrais clics, comme un joueur : appeler le serveur directement avait caché que le jeu n'envoie rien en mode aventure.
		verifier(c.computeOnClient(m -> m.gameMode.getPlayerMode().getName()).equals("adventure"), "pas en aventure dans les Cryptes");
		srv.runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			int n = p.level().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(40), x -> x.entityTags().contains("cabane_nid")).size();
			verifier(n == 3, "nids : " + n + " au lieu de 3");
		});
		for (int[] n : new int[][] {{-6, -40}, {6, -42}, {7, -32}}) {
			double l = Math.hypot(n[0], n[1] + 37), x = n[0] + .5 - n[0] / l * 2, z = 5000 + n[1] + .5 - (n[1] + 37) / l * 2;
			var nid = new net.minecraft.core.BlockPos(n[0], 57, 5000 + n[1]);
			for (int i = 0; i < 25 && !vide(srv, nid); i++) {
				tuer(c, srv);
				srv.runCommand("execute in cabane:arenes run tp " + moi + " " + x + " 57 " + z + " facing " + (n[0] + .5) + " 56 " + (5000 + n[1] + .5));
				c.waitTicks(4);
				if (i == 0) c.takeScreenshot("nid-vise");
				c.getInput().pressKey(o -> o.keyAttack);
				c.waitTicks(9);
			}
			if (!vide(srv, nid)) c.takeScreenshot("nid-bloque");
			verifier(vide(srv, nid), "nid impossible à casser : " + nid + ", visé : " + c.computeOnClient(m -> m.hitResult + " " + (m.hitResult instanceof net.minecraft.world.phys.EntityHitResult h ? h.getEntity() : "")));
		}
		ouvrir(c, srv, 14, 57, -36);
		aller(c, s, moi, 21.5, 57, -35.5, -90);
		c.waitTicks(40);
		c.takeScreenshot("cryptes-3-pont-" + niveau);
		// Un spectre tombé du pont remonte.
		srv.runCommand("execute in cabane:arenes run tp @e[type=cabane:spectre,limit=1] 29.5 54.5 4969.5");
		c.waitTicks(30);
		srv.runOnServer(m -> verifier(monstres(m).stream().noneMatch(x -> x.getY() < 55.7) && !monstres(m).isEmpty(), "un spectre reste sous le pont"));
		// Tomber dans la lave ramène au début de la salle.
		aller(c, s, moi, 29.5, 54.5, -30.5, 180);
		// Dès le retour : ensuite, les spectres peuvent le repousser vers le pont.
		c.waitFor(m -> m.player.getX() < 27 && m.player.getY() > 56);
		aller(c, s, moi, 42.5, 57, -41.5, 180);
		ouvrir(c, srv, 42, 57, -47);
		aller(c, s, moi, 42.5, 51, -61.5, 180);
		c.waitTicks(40);
		c.takeScreenshot("cryptes-4-gelee-" + niveau);
		// L'onde du Gardien part vraiment : une faute dans une commande passerait inaperçue.
		boolean onde = false;
		for (int i = 0; i < 500 && !onde; i++) { c.waitTicks(1); onde = c.computeOnClient(m -> m.player.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)); }
		verifier(onde, "aucune onde du Gardien");
		c.waitTicks(20);
		srv.runCommand("damage " + moi + " 1 minecraft:indirect_magic by @e[tag=cabane_gardien0,limit=1]");
		srv.runOnServer(m -> { var d = m.getPlayerList().getPlayers().get(0).getLastDamageSource(); verifier(d != null, "l'onde ne blesse pas"); });
		if (dur) {
			// À mi-vie, il se fige en glace au fond, continue ses ondes, puis se libère quand ses gardes tombent.
			srv.runCommand("kill @e[type=cabane:garde]");
			c.waitTicks(50);
			srv.runCommand("execute in cabane:arenes run damage @e[tag=cabane_gardien0,limit=1] 450 minecraft:generic");
			c.waitTicks(50);
			aller(c, s, moi, 42.5, 51, -66.5, 180);
			c.waitTicks(15);
			c.takeScreenshot("cryptes-4-glace");
			srv.runOnServer(m -> { var b = boss(m); verifier(b.isNoAi() && b.distanceToSqr(42.5, 51, 4924.5) < 2 && monstres(m).size() == 4, "le Gardien n'est pas figé au fond : " + b.position() + ", " + monstres(m).size()); });
			aller(c, s, moi, 42.5, 51, -71.5, 180);
			srv.runCommand("effect clear " + moi + " slowness");
			boolean encore = false;
			// Les gardes le repoussent : on le ramène, sinon il finit hors de portée de l'onde.
			for (int i = 0; i < 300 && !encore; i++) { if (i % 10 == 9) srv.runCommand("execute in cabane:arenes run tp " + moi + " 42.5 51 4928.5 180 0"); c.waitTicks(1); encore = c.computeOnClient(m -> m.player.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)); }
			srv.runOnServer(m -> { var p = m.getPlayerList().getPlayers().get(0); SUITE = p.distanceTo(boss(m)) + " blocs, " + p.position(); });
			verifier(encore, "figé, le Gardien n'attaque plus : " + SUITE);
			srv.runCommand("kill @e[type=cabane:garde]");
			c.waitTicks(110);
			srv.runOnServer(m -> verifier(!boss(m).isNoAi(), "le Gardien reste figé"));
			aller(c, s, moi, 42.5, 51, -61.5, 180);
		}
		// Perdre une vie : on reste dans la Crypte, soigné.
		srv.runCommand("effect clear " + moi);
		srv.runCommand("damage " + moi + " 1000 minecraft:generic");
		c.waitTicks(10);
		srv.runCommand("effect give " + moi + " resistance 600 4 true");
		verifier(c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("cabane:arenes") && c.computeOnClient(m -> m.player.getHealth()) > 15, "une chute fait sortir");
		c.waitTicks(80);
		ouvrir(c, srv, 28, 51, -74);
		aller(c, s, moi, 9.5, 45, -73.5, 90);
		c.waitTicks(50);
		c.takeScreenshot("cryptes-5-trone-" + niveau);
		c.waitTicks(60);
		if (dur) {
			// Ses gardes le protègent, et sans eux il redevient vulnérable.
			String mal = "execute in cabane:arenes run damage @e[tag=cabane_gardien0,limit=1] ";
			srv.runCommand(mal + "1200 minecraft:generic");
			c.waitTicks(50);
			c.takeScreenshot("cryptes-5-protege");
			float avant = vieBoss(srv);
			verifier(avant < 667 && srv.computeOnServer(m -> monstres(m).size()) == 5, "gardes du Seigneur : " + avant);
			srv.runCommand(mal + "300 minecraft:generic");
			c.waitTicks(5);
			verifier(vieBoss(srv) == avant, "le Seigneur n'est pas protégé");
			srv.runCommand("kill @e[type=cabane:garde]");
			c.waitTicks(60);
			srv.runCommand(mal + "300 minecraft:generic");
			c.waitTicks(5);
			verifier(vieBoss(srv) < avant, "le Seigneur reste protégé");
		}
		// Il se relève une fois.
		tuer(c, srv); c.waitTicks(120);
		verifier(c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("cabane:arenes"), "le Seigneur ne se relève pas");
		tuer(c, srv); c.waitTicks(100);
		verifier(c.computeOnClient(m -> m.level.dimension().identifier().toString()).equals("minecraft:overworld"), "pas sorti des Cryptes");
		verifier(compter(c, it(metal)) >= combien && compter(c, net.minecraft.world.item.Items.IRON_INGOT) == fer, "butin des Cryptes");
	}

	private static void tuer(ClientGameTestContext c, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext s) { s.runCommand("execute in cabane:arenes positioned 20 56 4962 run kill @e[type=!player,type=!interaction,distance=..120]"); }

	/** Vide la salle, vague après vague, jusqu'à ce que sa grille s'ouvre. */
	private static void ouvrir(ClientGameTestContext c, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext s, int x, int y, int z) {
		var grille = new net.minecraft.core.BlockPos(x, y, 5000 + z);
		for (int i = 0; i < 20 && !vide(s, grille); i++) { tuer(c, s); c.waitTicks(40); }
		verifier(vide(s, grille), "grille fermée : " + grille);
	}

	private static volatile String SUITE = "";

	private static boolean vide(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext s, net.minecraft.core.BlockPos b) { return s.computeOnServer(m -> m.getPlayerList().getPlayers().get(0).level().getBlockState(b).isAir()); }

	private static java.util.List<net.minecraft.world.entity.Mob> monstres(net.minecraft.server.MinecraftServer m) {
		var p = m.getPlayerList().getPlayers().get(0);
		return p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(80), net.minecraft.world.entity.LivingEntity::isAlive);
	}

	private static float vieBoss(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext s) {
		return s.computeOnServer(m -> boss(m).getHealth());
	}

	private static net.minecraft.world.entity.Mob boss(net.minecraft.server.MinecraftServer m) { return monstres(m).stream().filter(x -> x.entityTags().contains("cabane_gardien0")).findFirst().orElseThrow(); }

	private static void aller(ClientGameTestContext c, TestSingleplayerContext s, String moi, double x, double y, double z, int yaw) {
		s.getServer().runCommand("execute in cabane:arenes run tp " + moi + " " + x + " " + y + " " + (5000 + z) + " " + yaw + " 5");
		c.waitTicks(5);
		s.getConnection().waitForChunksRender();
	}

	/** L'île du spawn et sa zone sûre. */
	private static void essaiSpawn(ClientGameTestContext c, TestSingleplayerContext s, String moi) {
		c.runOnClient(m -> m.player.connection.sendCommand("creerspawn oui"));
		c.waitTicks(100);
		s.getConnection().waitForChunksRender();
		c.takeScreenshot("spawn-arrivee");
		double[] ile = c.computeOnClient(m -> new double[] {Math.floor(m.player.getX()), Math.floor(m.player.getY()) - 1, Math.floor(m.player.getZ()) - 24});
		int x = (int) ile[0], y = (int) ile[1], z = (int) ile[2];
		if (y < 140) throw new AssertionError("pas sur l'île : " + y);
		s.getServer().runCommand("effect clear " + moi);
		s.getServer().runCommand("effect give " + moi + " instant_health 1 4");
		c.waitTicks(5);
		s.getServer().runCommand("damage " + moi + " 8 minecraft:player_attack");
		s.getServer().runCommand("setblock " + (x + 1) + " " + (y + 1) + " " + (z + 20) + " minecraft:stone");
		s.getServer().runCommand("summon minecraft:tnt " + (x + 2) + " " + (y + 1) + " " + (z + 20) + " {fuse:1}");
		s.getServer().runCommand("summon minecraft:zombie " + (x + 3) + " " + (y + 1) + " " + (z + 20));
		s.getServer().runOnServer(m -> {
			var p = m.getPlayerList().getPlayers().get(0);
			p.gameMode.destroyBlock(new net.minecraft.core.BlockPos(x + 2, y, z + 20));
		});
		c.waitTicks(40);
		s.getServer().runOnServer(m -> {
			var l = m.overworld();
			if (l.getBlockState(new net.minecraft.core.BlockPos(x + 2, y, z + 20)).isAir()) throw new AssertionError("bloc du spawn cassé");
			if (!l.getBlockState(new net.minecraft.core.BlockPos(x + 1, y + 1, z + 20)).isAir()) throw new AssertionError("bloc posé au spawn");
			if (!l.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, m.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(40)).isEmpty()) throw new AssertionError("monstre au spawn");
		});
		if (c.computeOnClient(m -> m.player.getHealth()) < 20) throw new AssertionError("blessé en zone sûre");
		// Photos depuis les airs et devant chaque endroit.
		s.getServer().runCommand("gamemode spectator " + moi);
		int[][] vues = {{95, 60, 95, 0, 10, 0}, {-70, 40, 75, 0, 15, 0}, {-14, 12, 104, -14, -2, 80}, {-12, -2, 76, -12, -2, 79}, {-60, 14, 22, -92, 8, 20}, {40, 8, 34, 64, -4, 56}, {22, 14, -50, 22, 12, -84}, {78, 8, 6, 80, 6, -24}, {-34, 30, -40, -62, 24, -62}};
		String[] noms = {"ile-1", "ile-2", "marche", "rosalie", "portails", "arene", "cryptes", "boss", "chateau"};
		for (int i = 0; i < noms.length; i++) {
			int[] v = vues[i];
			s.getServer().runCommand("tp " + moi + " " + (x + v[0]) + " " + (y + v[1]) + " " + (z + v[2]) + " facing " + (x + v[3]) + " " + (y + v[4]) + " " + (z + v[5]));
			c.waitTicks(10);
			s.getConnection().waitForChunksRender();
			c.waitTicks(10);
			c.takeScreenshot("spawn-" + noms[i]);
		}
		s.getServer().runCommand("gamemode survival " + moi);
		// S'approcher d'un portail ouvre sa page.
		s.getServer().runCommand("tp " + moi + " " + (x - 90) + ".5 " + (y + 4) + " " + (z + 30) + ".5");
		c.waitForScreen(EcranMenu.class);
		c.setScreen(() -> null);
		// Sauter de l'île ne blesse pas, et le socle ramène en haut.
		s.getServer().runCommand("tp " + moi + " " + (x + 45) + " " + y + " " + (z + 10));
		c.waitTicks(200);
		if (c.computeOnClient(m -> m.player.getHealth()) < 20) throw new AssertionError("blessé en sautant de l'île");
		c.takeScreenshot("spawn-en-bas");
		s.getServer().runOnServer(m -> {
			var p = new net.minecraft.core.BlockPos.MutableBlockPos(x, y - 50, z);
			while (m.overworld().getBlockState(p).isAir()) p.move(0, -1, 0);
			m.getCommands().performPrefixedCommand(m.createCommandSourceStack(), "tp " + moi + " " + (x + .5) + " " + (p.getY() + 1) + " " + (z + .5));
		});
		c.waitTicks(60);
		if (c.computeOnClient(m -> m.player.getY()) < y - 5) throw new AssertionError("le socle ne remonte pas");
		// Dehors, on est de nouveau vulnérable.
		s.getServer().runCommand("spreadplayers " + (x + 200) + " " + z + " 0 1 false " + moi);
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
