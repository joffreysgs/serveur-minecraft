package fr.cabane;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ce que font les armes et les sticks. Le serveur décide de tout. */
final class Pouvoirs {
	/** recharge en secondes ; effets au format de la commande effect. */
	private record Stick(int recharge, Consumer<ServerPlayer> action, String... effets) {}

	private static final Consumer<ServerPlayer> RIEN = p -> { };
	private static final Map<String, Stick> STICKS = new LinkedHashMap<>();
	private static final int ENTRE_DEUX = 60;
	/** 10 utilisations ; une usure large, pour que le rangement automatique ne le croie pas sur le point de casser. */
	static final int USURE_GOD = 1000, PAR_USAGE = 100;

	static {
		STICKS.put("vitesse", new Stick(25, RIEN, "speed 8 1"));
		STICKS.put("force", new Stick(35, RIEN, "strength 6 0"));
		STICKS.put("saut", new Stick(20, RIEN, "jump_boost 6 2"));
		STICKS.put("soin", new Stick(30, p -> p.heal(6)));
		STICKS.put("resistance", new Stick(40, RIEN, "resistance 4 1"));
		STICKS.put("ombre", new Stick(45, RIEN, "invisibility 6 0"));
		STICKS.put("gel", new Stick(40, p -> { for (LivingEntity e : devant(p, 8, .75)) geler(e, 2); }));
		STICKS.put("elan", new Stick(20, Pouvoirs::elan));
		STICKS.put("god", new Stick(180, p -> p.heal(6), "speed 5 1", "strength 5 0", "jump_boost 5 2", "regeneration 5 2", "resistance 5 1", "fire_resistance 5 0", "invisibility 5 0"));
	}

	static List<String> sticks() { return List.copyOf(STICKS.keySet()); }

	private record Serie(UUID cible, int coups, long fin) {}
	private static final Map<UUID, Serie> series = new HashMap<>();

	static void vider() { series.clear(); }

	static void enregistrer() {
		UseItemCallback.EVENT.register((joueur, level, main) -> {
			if (main != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
			ItemStack s = joueur.getItemInHand(main);
			String n = Materiaux.nom(s);
			boolean arme = n.equals("baton_celeste") || joueur.isShiftKeyDown() && (n.equals("epee_volcan") || n.equals("epee_etoile"));
			if (!n.startsWith("stick_") && !arme) return InteractionResult.PASS;
			if (!(joueur instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
			if (p.getCooldowns().isOnCooldown(s)) return InteractionResult.FAIL;
			if (Zone.sur(p)) { Outils.refuser(p, "Pas de pouvoir en zone sûre."); return InteractionResult.FAIL; }
			return arme ? lancer(p, s, n) : stick(p, s, n.substring(6));
		});
	}

	private static InteractionResult stick(ServerPlayer p, ItemStack s, String nom) {
		Stick k = STICKS.get(nom);
		if (nom.equals("god")) {
			if (s.getDamageValue() >= USURE_GOD) { Outils.refuser(p, "Ton stick GOD est vide. Recharge-le à la Forge avec une âme du Seigneur."); return InteractionResult.FAIL; }
			s.setDamageValue(Math.min(USURE_GOD, s.getDamageValue() + PAR_USAGE));
		}
		for (String e : k.effets) Outils.run("effect give " + Outils.nom(p) + " minecraft:" + e);
		k.action.accept(p);
		// Trois secondes entre deux sticks : on ne les enchaîne pas tous d'un coup.
		for (String autre : STICKS.keySet()) {
			ItemStack o = new ItemStack(Materiaux.objet("stick_" + autre));
			if (!autre.equals(nom) && !p.getCooldowns().isOnCooldown(o)) p.getCooldowns().addCooldown(o, ENTRE_DEUX);
		}
		p.getCooldowns().addCooldown(s, k.recharge * 20);
		p.level().sendParticles(nom.equals("god") ? ParticleTypes.FIREWORK : ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), nom.equals("god") ? 60 : 18, .5, .8, .5, .08);
		Outils.son(Outils.nom(p), nom.equals("god") ? "item.totem.use" : "block.amethyst_block.resonate");
		return InteractionResult.SUCCESS;
	}

	private static void elan(ServerPlayer p) {
		Vec3 r = p.getLookAngle();
		p.setDeltaMovement(r.x * 1.7, Math.max(.35, r.y * .9 + .2), r.z * 1.7);
		p.syncVelocity = true;
		p.resetFallDistance();
	}

	private static void geler(LivingEntity e, int secondes) {
		if (e instanceof ServerPlayer p && Zone.sur(p)) return;
		Outils.run("effect give " + e.getUUID() + " minecraft:slowness " + secondes + " 6");
		e.setTicksFrozen(160);
		if (e.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1, e.getZ(), 30, .4, .8, .4, .02);
	}

	/** Ceux qui sont devant le joueur, jusqu'à cette distance ; ouverture : 1 tout droit, 0 tout ce qui est devant. */
	private static List<LivingEntity> devant(ServerPlayer p, double portee, double ouverture) {
		Vec3 oeil = p.getEyePosition(), r = p.getLookAngle();
		return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(portee), e -> e != p && e.isAlive() && e.distanceTo(p) <= portee && e.getBoundingBox().getCenter().subtract(oeil).normalize().dot(r) > ouverture && p.hasLineOfSight(e));
	}

	private static InteractionResult lancer(ServerPlayer p, ItemStack s, String n) {
		switch (n) {
			case "epee_volcan" -> {
				for (LivingEntity e : devant(p, 6, .3)) if (e.hurtServer(p.level(), p.damageSources().playerAttack(p), 6)) e.igniteForSeconds(4);
				Vec3 r = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
				for (int d = 1; d <= 6; d++) p.level().sendParticles(ParticleTypes.FLAME, p.getX() + r.x * d, p.getY() + .2, p.getZ() + r.z * d, 14, d * .22, .1, d * .22, .02);
				Outils.son(Outils.nom(p), "entity.blaze.shoot");
				p.getCooldowns().addCooldown(s, 160);
			}
			case "epee_etoile" -> { trait(p, 16, 9, true, ParticleTypes.END_ROD); p.getCooldowns().addCooldown(s, 120); }
			default -> { trait(p, 24, 7, false, ParticleTypes.FIREWORK); p.getCooldowns().addCooldown(s, 24); }
		}
		s.hurtAndBreak(1, p, InteractionHand.MAIN_HAND);
		return InteractionResult.SUCCESS;
	}

	/** Un trait de lumière, arrêté par les murs. */
	private static void trait(ServerPlayer p, double portee, float degats, boolean traverse, ParticleOptions grain) {
		Vec3 a = p.getEyePosition().subtract(0, .2, 0), r = p.getLookAngle();
		double fin = p.pick(portee, 0, false).getLocation().distanceTo(p.getEyePosition());
		List<LivingEntity> cibles = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, new AABB(a, a.add(r.scale(fin))).inflate(1.5), e -> e != p && e.isAlive()));
		for (double d = 1; d < fin; d += .5) {
			Vec3 q = a.add(r.scale(d));
			p.level().sendParticles(grain, q.x, q.y, q.z, 1, 0, 0, 0, 0);
			for (LivingEntity e : List.copyOf(cibles)) if (e.getBoundingBox().inflate(.3).contains(q)) {
				cibles.remove(e);
				e.hurtServer(p.level(), p.damageSources().playerAttack(p), degats);
				if (!traverse) { Outils.son(Outils.nom(p), "block.amethyst_block.hit"); return; }
			}
		}
		Outils.son(Outils.nom(p), "block.amethyst_block.chime");
	}

	/** Un coup vient de porter. */
	static void frappe(LivingEntity cible, DamageSource s) {
		if (!(s.getEntity() instanceof LivingEntity a) || a == cible) return;
		ItemStack arme = s.getWeaponItem();
		if (arme == null) return;
		switch (Materiaux.nom(arme)) {
			case "arc_blizzard" -> geler(cible, 1);
			case "epee_hiver" -> {
				Serie v = series.get(a.getUUID());
				int n = v != null && v.cible.equals(cible.getUUID()) && v.fin > System.currentTimeMillis() ? v.coups + 1 : 1;
				if (n >= 3) { geler(cible, 2); series.remove(a.getUUID()); } else series.put(a.getUUID(), new Serie(cible.getUUID(), n, System.currentTimeMillis() + 3000));
			}
			case "marteau_racines" -> { if (cible.getRandom().nextInt(3) == 0) Outils.run("effect give " + cible.getUUID() + " minecraft:slowness 1 5"); }
			case "hache_magma" -> cible.igniteForSeconds(4);
			case "epee_volcan" -> cible.igniteForSeconds(2);
			default -> { }
		}
	}

	static void tue(ServerPlayer p) { if (Materiaux.nom(p.getMainHandItem()).equals("epee_seve")) p.heal(2); }
}
