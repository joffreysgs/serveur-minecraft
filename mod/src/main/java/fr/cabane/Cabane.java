package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Cabane implements ModInitializer {
	static final Logger LOG = LoggerFactory.getLogger("Cabane");

	// shortcut: les blocs posés sont oubliés au redémarrage et au-delà de 50 000, à enregistrer si quelqu'un en abuse
	private static final Set<String> poses = Collections.newSetFromMap(new LinkedHashMap<>() {
		@Override protected boolean removeEldestEntry(Map.Entry<String, Boolean> e) { return size() > 50_000; }
	});

	public static void pose(Level l, BlockPos pos) { poses.add(l.dimension().identifier() + " " + pos.asLong()); }

	@Override
	public void onInitialize() {
		Reseau.enregistrer();
		Materiaux.enregistrer();
		Creatures.enregistrer();
		Pouvoirs.enregistrer();
		Fermes.enregistrer();
		Combat.enregistrer();
		ServerLifecycleEvents.SERVER_STARTING.register(s -> {
			Outils.serveur = s;
			Donnees.charger(s.getWorldPath(LevelResource.ROOT));
			Duels.vider(); Boss.vider(); Cryptes.vider(); Lieux.vider(); Zone.vider(); Machines.vider(); Metiers.vider(); Pouvoirs.vider(); Fermes.vider(); Xray.vider(); poses.clear();
		});
		// Certains mods livrent des bâtiments dans un ancien format : convertis pendant la création du terrain, ils la bloquent environ une fois sur deux.
		ServerLifecycleEvents.SERVER_STARTING.register(Cabane::chargerBatiments);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, r, ok) -> chargerBatiments(s));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> { Moderation.preparerEquipes(); Zone.premierDemarrage(); });
		// Avant l'arrêt, on rend leurs affaires à ceux qui combattent encore.
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) { Duels.depart(p); Boss.depart(p); Cryptes.depart(p); }
			Donnees.sauver();
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> { for (ServerPlayer p : s.getPlayerList().getPlayers()) Materiaux.instant(p); if (s.getTickCount() % 20 == 0) seconde(); });
		ServerPlayerEvents.JOIN.register(Cabane::arrivee);
		ServerPlayerEvents.LEAVE.register(p -> { Duels.depart(p); Boss.depart(p); Cryptes.depart(p); Zone.depart(p); Machines.depart(p); Donnees.sauver(); });
		ServerPlayerEvents.AFTER_RESPAWN.register((vieux, neuf, vivant) -> { if (Donnees.de(neuf).gele) Outils.immobiliser(Outils.nom(neuf), true); });
		ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, degats) -> {
			if (!(e instanceof ServerPlayer p) || !(Duels.occupe(p) || Boss.occupe(p) || Cryptes.occupe(p))) return true;
			p.setHealth(p.getMaxHealth());
			if (Duels.occupe(p)) Duels.perdre(p); else if (Boss.occupe(p)) Boss.tomber(p); else Cryptes.tomber(p);
			return false;
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, degats) -> !(e instanceof ServerPlayer p && Donnees.de(p).gele) && Zone.degatsPermis(e, source));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, recus, pare) -> { Zone.blesse(e, source); Materiaux.frappe(e, source); Pouvoirs.frappe(e, source); if (e instanceof Enemy && source.getEntity() instanceof ServerPlayer p) Metiers.touche(p, e); });
		PlayerBlockBreakEvents.BEFORE.register((level, joueur, pos, etat, be) -> !(joueur instanceof ServerPlayer p && Zone.interdit(p, pos)));
		AttackEntityCallback.EVENT.register((joueur, level, main, cible, vise) -> joueur instanceof ServerPlayer p && cible.entityTags().contains("cabane_nid") && Cryptes.frapper(p, cible.blockPosition()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		AttackBlockCallback.EVENT.register((joueur, level, main, pos, face) -> joueur instanceof ServerPlayer p && Cryptes.frapper(p, pos.immutable()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((joueur, level, main, vise) -> joueur instanceof ServerPlayer p && main == InteractionHand.MAIN_HAND && Metiers.recolter(p, vise.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		// Les seaux ne passent pas par le bloc visé.
		UseItemCallback.EVENT.register((joueur, level, main) -> joueur instanceof ServerPlayer p && p.getItemInHand(main).getItem() instanceof BucketItem && (Zone.interdit(p, p.blockPosition())) ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
			if (e instanceof ServerPlayer p) {
				Donnees.de(p).retour = Outils.ici(p);
				p.sendSystemMessage(Outils.texte("Tu es mort en " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ() + ". Tes objets sont dans une tombe.", "#ffb59e").append(Outils.bouton("Y retourner", "/back")));
				return;
			}
			Boss.mort(e);
			if (!(e instanceof Enemy) || !(source.getEntity() instanceof ServerPlayer p)) return;
			Pouvoirs.tue(p);
			Fermes.tue(p, e);
			Cryptes.tue(p, e);
			// Les monstres d'une ferme ne donnent que leur butin.
			if (!Arene.dedans(p) && !e.entityTags().contains("cabane_ferme")) chasse(p, e);
		});
		PlayerBlockBreakEvents.AFTER.register((level, joueur, pos, etat, be) -> {
			if (!(joueur instanceof ServerPlayer p)) return;
			// casse() oublie le bloc posé : il faut le savoir avant.
			boolean naturel = !poses.contains(level.dimension().identifier() + " " + pos.asLong());
			if (!p.isCreative()) casse(p, level, pos, etat);
			Metiers.casse(p, pos, etat, naturel);
			Materiaux.marteler(p, pos, etat);
		});
		CommandRegistrationCallback.EVENT.register((d, acces, env) -> commandes(d));
	}

	private static void arrivee(ServerPlayer p) {
		boolean nouveau = !Donnees.tout.joueurs.containsKey(p.getUUID());
		Donnees.Joueur j = Donnees.de(p);
		if (j.grade.ordinal() > Grade.ADMIN.ordinal() && Moderation.operateur(p)) j.grade = Grade.FONDATEUR;
		// Coupure en plein combat : on rend tout maintenant.
		if (j.sac != null || j.avantArene != null || Arene.dedans(p)) {
			if (j.avantArene == null) j.avantArene = Donnees.tout.lieux.get("spawn");
			Arene.sortir(p);
		} else Outils.immobiliser(Outils.nom(p), j.gele);
		Outils.run("tag " + Outils.nom(p) + " remove cabane_combat");
		for (int i = 0; i < 4; i++) Outils.run("tag " + Outils.nom(p) + " remove cabane_crypte" + i);
		Moderation.afficherGrade(p);
		if (nouveau && Donnees.tout.ile != null) Outils.aller(p, Donnees.tout.lieux.get("spawn"));
		p.sendSystemMessage(Outils.texte((nouveau ? "Bienvenue " : "Content de te revoir ") + Outils.nom(p) + ".", "#ffb84a").append(Outils.bouton("Ouvrir le menu", "/menu")));
		if (nouveau && Donnees.tout.ile != null) p.sendSystemMessage(Outils.texte("Promène-toi sur l'archipel, puis pars te faire une base.", "#dfe6f5").append(Outils.bouton("Partir en survie", "/survie")));
		Donnees.sauver();
	}

	private static void chasse(ServerPlayer p, LivingEntity e) {
		String nom = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		Economie.travailler(p, 3, 3);
		Economie.gagner(p, 1);
		if (nom.equals("wither_skeleton") && p.getRandom().nextInt(3) == 0) e.spawnAtLocation(p.level(), new net.minecraft.world.item.ItemStack(Materiaux.objet("os_calcine")));
		Economie.fait(p, "monstre");
		if (nom.equals("creeper") || nom.equals("skeleton")) Economie.fait(p, nom.equals("creeper") ? "creeper" : "squelette");
	}

	private static void casse(ServerPlayer p, Level level, BlockPos pos, BlockState etat) {
		boolean pose = poses.remove(level.dimension().identifier() + " " + pos.asLong());
		String nom = BuiltInRegistries.BLOCK.getKey(etat.getBlock()).getPath();
		if (etat.getBlock() instanceof CropBlock c) {
			if (c.isMaxAge(etat)) { Economie.travailler(p, 2, 1); Economie.fait(p, "recolte"); }
			return;
		}
		if (pose) return;
		if (nom.endsWith("_ore") || nom.startsWith("minerai_") || nom.equals("ancient_debris")) {
			int xp = nom.contains("braisite") || nom.contains("astrium") ? 20 : nom.contains("givrine") || nom.contains("diamond") || nom.contains("emerald") || nom.equals("ancient_debris") ? 12 : nom.contains("coal") || nom.contains("copper") ? 2 : 4;
			Economie.travailler(p, 0, xp);
			Economie.fait(p, "minerai");
			if (nom.contains("iron")) Economie.fait(p, "fer");
			if (nom.contains("diamond")) Economie.fait(p, "diamant");
		} else if (nom.endsWith("_log") || nom.endsWith("_stem")) {
			if (nom.startsWith("stripped") || nom.contains("melon") || nom.contains("pumpkin")) return;
			Economie.travailler(p, 1, 1);
			Economie.fait(p, "buche");
		} else if (nom.equals("stone") || nom.equals("deepslate")) Economie.fait(p, "pierre");
	}

	private static int secondes;

	private static void seconde() {
		Actions.seconde();
		Duels.seconde();
		Boss.seconde();
		Cryptes.seconde();
		Zone.seconde();
		Metiers.seconde();
		Fermes.seconde();
		Xray.seconde();
		if (++secondes % 60 == 0) Donnees.sauver();
		List<ServerPlayer> joueurs = Outils.serveur.getPlayerList().getPlayers();
		JsonArray liste = new JsonArray();
		joueurs.stream().sorted(Comparator.comparing((ServerPlayer p) -> Donnees.de(p).grade).thenComparing(Outils::nom)).forEach(p -> {
			Donnees.Joueur j = Donnees.de(p);
			JsonObject x = new JsonObject();
			x.addProperty("nom", Outils.nom(p));
			x.addProperty("id", p.getUUID().toString());
			x.addProperty("grade", j.grade.nom);
			x.addProperty("fond", j.grade.fond);
			x.addProperty("encre", j.grade.encre);
			x.addProperty("equipe", j.grade.equipe());
			liste.add(x);
		});
		for (ServerPlayer p : List.copyOf(joueurs)) {
			Donnees.Joueur j = Donnees.de(p);
			j.secondes++;
			Materiaux.seconde(p);
			if (j.secondes >= 36_000 && j.grade == Grade.JOUEUR) {
				Moderation.grader(j.nom, Grade.HABITUE);
				Outils.annoncer(Outils.texte(j.nom + " passe Habitué après 10 heures de jeu.", "#8fc255"));
			}
			JsonObject o = new JsonObject();
			o.addProperty("serveur", Outils.serveur.getMotd());
			o.addProperty("grade", j.grade.nom);
			o.addProperty("fond", j.grade.fond);
			o.addProperty("pieces", j.pieces);
			o.addProperty("max", Outils.serveur.getMaxPlayers());
			o.addProperty("parcelle", Parcelles.nom(p));
			o.addProperty("cadeau", Economie.cadeauPret(j));
			o.add("joueurs", liste);
			JsonObject quete = Economie.queteEnCours(p);
			if (quete != null) o.add("quete", quete);
			Reseau.envoyer(p, "hud", o);
		}
	}

	// --- commandes ---

	private interface Effet { void faire(ServerPlayer p, String mot) throws CommandSyntaxException; }

	private static LiteralArgumentBuilder<CommandSourceStack> seule(String nom, Effet e) {
		return Commands.literal(nom).executes(c -> { e.faire(c.getSource().getPlayerOrException(), null); return 1; });
	}

	private static RequiredArgumentBuilder<CommandSourceStack, String> mot(String nom, Function<CommandContext<CommandSourceStack>, Collection<String>> idees, Effet e) {
		return Commands.argument(nom, StringArgument.word()).suggests(idees(idees)).executes(c -> { e.faire(c.getSource().getPlayerOrException(), StringArgument.getString(c, nom)); return 1; });
	}

	@SuppressWarnings("unchecked") // toujours appelé côté serveur, donc avec une source serveur
	private static SuggestionProvider<CommandSourceStack> idees(Function<CommandContext<CommandSourceStack>, Collection<String>> f) {
		return SuggestionProviders.serverOnly((serveur, c, b) -> SuggestionContext.suggest(f.apply((CommandContext<CommandSourceStack>) (CommandContext<?>) c), b));
	}

	private static Collection<String> joueurs(CommandContext<CommandSourceStack> c) { return Outils.serveur.getPlayerList().getPlayers().stream().map(Outils::nom).toList(); }

	private static Collection<String> maisons(CommandContext<CommandSourceStack> c) {
		ServerPlayer p = c.getSource().getPlayer();
		return p == null ? List.of() : Donnees.de(p).maisons.keySet();
	}

	private static Collection<String> lieux(CommandContext<CommandSourceStack> c) { return Donnees.tout.lieux.keySet(); }

	private static void commandes(CommandDispatcher<CommandSourceStack> d) {
		for (String page : List.of("menu", "boutique", "quetes", "grades", "regles")) d.register(seule(page, (p, m) -> Actions.ouvrir(p, page)));
		d.register(seule("home", Lieux::maison).then(mot("nom", Cabane::maisons, Lieux::maison)));
		d.register(seule("homes", (p, m) -> Actions.ouvrir(p, "menu")));
		d.register(seule("sethome", Lieux::poserMaison).then(mot("nom", Cabane::maisons, Lieux::poserMaison)));
		d.register(Commands.literal("delhome").then(mot("nom", Cabane::maisons, Lieux::oterMaison)));
		d.register(seule("warps", (p, m) -> Actions.ouvrir(p, "lieux")));
		d.register(Commands.literal("warp").then(mot("nom", Cabane::lieux, Lieux::lieu)));
		d.register(seule("spawn", (p, m) -> Lieux.lieu(p, "spawn")));
		d.register(seule("survie", (p, m) -> Zone.aventure(p)));
		d.register(seule("back", (p, m) -> Lieux.retour(p)));
		d.register(Commands.literal("tpa").then(mot("pseudo", Cabane::joueurs, Lieux::demander)));
		d.register(seule("tpaccept", (p, m) -> Lieux.repondre(p, true)));
		d.register(seule("tpdeny", (p, m) -> Lieux.repondre(p, false)));
		d.register(seule("boss", (p, m) -> Boss.rejoindre(p, null)));
		d.register(seule("cryptes", (p, m) -> Actions.ouvrir(p, "cryptes"))
			.then(seule("rejoindre", (p, m) -> Cryptes.demander(p, "rejoindre"))).then(seule("quitter", (p, m) -> Cryptes.demander(p, "quitter"))));
		d.register(seule("duel", (p, m) -> Actions.ouvrir(p, "duels"))
			.then(seule("accepter", (p, m) -> Duels.repondre(p, true))).then(seule("refuser", (p, m) -> Duels.repondre(p, false)))
			.then(seule("file", (p, m) -> Duels.file(p, "chevalier")))
			.then(mot("pseudo", Cabane::joueurs, (p, m) -> Duels.defier(p, m, "chevalier", 0))));
		d.register(Commands.literal("payer").then(Commands.argument("pseudo", StringArgument.word()).suggests(idees(Cabane::joueurs))
			.then(Commands.argument("pieces", IntegerArgument.integer(1)).executes(c -> {
				ServerPlayer p = c.getSource().getPlayerOrException(), r = Outils.enLigne(StringArgument.getString(c, "pseudo"));
				int n = IntegerArgument.getInteger(c, "pieces");
				if (r == null || r == p) Outils.refuser(p, "Ce joueur n'est pas en ligne.");
				else if (!Economie.payer(p, n)) Outils.refuser(p, "Tu n'as pas assez de pièces.");
				else {
					Economie.gagner(r, n);
					Donnees.sauver();
					Outils.dire(p, "Tu donnes " + n + " pièces à " + Outils.nom(r) + ".");
					Outils.dire(r, Outils.nom(p) + " te donne " + n + " pièces.");
				}
				return 1;
			}))));
		d.register(Commands.literal("ff").requires(si(c -> joueur(c) != null && Moderation.modere(joueur(c))))
			.then(mot("pseudo", c -> Donnees.tout.joueurs.values().stream().map(j -> j.nom).toList(), Moderation::ouvrir)));
		d.register(seule("xray", (p, m) -> Moderation.agir(p, new String[] {"moderer", "xray"})).requires(si(c -> joueur(c) != null && Moderation.modere(joueur(c)))));
		d.register(Commands.literal("setwarp").requires(si(c -> joueur(c) != null && Moderation.administre(joueur(c)))).then(mot("nom", Cabane::lieux, Lieux::poserLieu)));
		d.register(Commands.literal("delwarp").requires(si(c -> joueur(c) != null && Moderation.administre(joueur(c)))).then(mot("nom", Cabane::lieux, (p, m) -> { Donnees.tout.lieux.remove(m); Outils.dire(p, "Lieu " + m + " supprimé."); })));
		Predicate<CommandSourceStack> admin = si(c -> joueur(c) != null && Moderation.administre(joueur(c)));
		d.register(seule("batir", (p, m) -> Zone.batir(p)).requires(admin));
		d.register(seule("creerspawn", (p, m) -> Zone.creer(p, false)).requires(admin).then(seule("oui", (p, m) -> Zone.creer(p, true))));
		// Utilisable depuis la fenêtre du serveur ; seul un opérateur ou un fondateur change les grades.
		d.register(Commands.literal("grade").requires(si(c -> c.permissionLevel().isEqualOrHigherThan(PermissionLevel.byId(3)) || joueur(c) != null && Donnees.de(joueur(c)).grade == Grade.FONDATEUR))
			.then(Commands.argument("pseudo", StringArgument.word()).suggests(idees(Cabane::joueurs))
				.then(Commands.argument("grade", StringArgument.word()).suggests(idees(c -> List.of("fondateur", "admin", "modo", "batisseur", "habitue", "joueur"))).executes(c -> {
					Grade g = Grade.lire(StringArgument.getString(c, "grade"));
					String nom = StringArgument.getString(c, "pseudo");
					boolean ok = g != null && Moderation.grader(nom, g);
					String r = g == null ? "Ce grade n'existe pas." : ok ? nom + " est maintenant " + g.nom + "." : nom + " n'est encore jamais venu.";
					c.getSource().sendSystemMessage(Outils.texte(r, "#f2f5fc"));
					return ok ? 1 : 0;
				}))));
	}

	private static void chargerBatiments(net.minecraft.server.MinecraftServer s) {
		if (!s.isDedicatedServer()) return;
		long t = System.currentTimeMillis();
		var batiments = s.getStructureTemplateManager();
		long n = batiments.listTemplates().toList().stream().filter(i -> batiments.get(i).isPresent()).count();
		LOG.info("{} bâtiments prêts en {} ms", n, System.currentTimeMillis() - t);
	}

	private static Predicate<CommandSourceStack> si(Predicate<PermissionContext> p) { return PermissionPredicates.custom(p, false); }

	private static ServerPlayer joueur(PermissionContext c) {
		CommandSourceStack s = c.get(PermissionContext.COMMAND_SOURCE_STACK);
		return s == null || Outils.serveur == null ? null : s.getPlayer();
	}
}
