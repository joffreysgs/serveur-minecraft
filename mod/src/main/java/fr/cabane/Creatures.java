package fr.cabane;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Nos monstres, nos boss et les habitants du spawn. Leur aspect vient de constructions/modeles3d.py. */
public final class Creatures {
	private record Genre(float l, float h, double vie, double degats, double vitesse, SoundEvent mal, SoundEvent mort) {}

	/** Tous les genres, par nom : le client leur donne le modèle du même nom. */
	public static final Map<String, EntityType<? extends Mob>> TYPES = new LinkedHashMap<>();

	static void enregistrer() {
		monstre("garde", new Genre(.7f, 2, 24, 4, .25, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH));
		monstre("araignee", new Genre(1.6f, 1.2f, 16, 3, .3, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH));
		monstre("spectre", new Genre(.7f, 2, 18, 4, .27, SoundEvents.VEX_HURT, SoundEvents.VEX_DEATH));
		monstre("gardien", new Genre(2.4f, 3.4f, 190, 7, .26, SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH));
		monstre("seigneur", new Genre(1.7f, 4, 400, 9, .3, SoundEvents.WITHER_SKELETON_HURT, SoundEvents.WITHER_DEATH));
		monstre("bete", new Genre(2.4f, 2.8f, 500, 12, .33, SoundEvents.RAVAGER_HURT, SoundEvents.RAVAGER_DEATH));
		monstre("reine", new Genre(1.2f, 3.6f, 340, 6, .28, SoundEvents.STRAY_HURT, SoundEvents.STRAY_DEATH));
		monstre("roi_os", new Genre(.7f, 2.1f, 380, 9, .28, SoundEvents.WITHER_SKELETON_HURT, SoundEvents.WITHER_SKELETON_DEATH));
		for (String n : new String[] {"marchande", "forgeron", "capitaine", "mage"}) {
			EntityType<Pnj> t = type(n, EntityType.Builder.<Pnj>of(Pnj::new, MobCategory.MISC).sized(.8f, 2));
			FabricDefaultAttributeRegistry.register(t, Mob.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1));
		}
	}

	private static <T extends Mob> EntityType<T> type(String nom, EntityType.Builder<T> b) {
		ResourceKey<EntityType<?>> cle = ResourceKey.create(Registries.ENTITY_TYPE, Reseau.id(nom));
		EntityType<T> t = Registry.register(BuiltInRegistries.ENTITY_TYPE, cle, b.clientTrackingRange(10).noLootTable().build(cle));
		TYPES.put(nom, t);
		return t;
	}

	private static void monstre(String nom, Genre g) {
		EntityType<Monstre> t = type(nom, EntityType.Builder.<Monstre>of((x, l) -> new Monstre(x, l, g), MobCategory.MONSTER).sized(g.l, g.h).fireImmune());
		FabricDefaultAttributeRegistry.register(t, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, g.vie).add(Attributes.ATTACK_DAMAGE, g.degats).add(Attributes.MOVEMENT_SPEED, g.vitesse).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1));
	}

	static final class Monstre extends Monster {
		private final Genre g;

		Monstre(EntityType<? extends Monster> t, Level l, Genre g) { super(t, l); this.g = g; }

		@Override
		protected void registerGoals() {
			goalSelector.addGoal(0, new FloatGoal(this));
			goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true));
			goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, .7));
			goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16));
			goalSelector.addGoal(8, new RandomLookAroundGoal(this));
			targetSelector.addGoal(1, new HurtByTargetGoal(this));
			targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
		}

		@Override protected SoundEvent getHurtSound(DamageSource s) { return g.mal; }

		@Override protected SoundEvent getDeathSound() { return g.mort; }
	}

	/** Un habitant du spawn : il regarde les joueurs, ne bouge pas, ne meurt pas, et un clic droit ouvre sa page. */
	static final class Pnj extends PathfinderMob {
		Pnj(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }

		@Override protected void registerGoals() { goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8, 1)); }

		@Override
		protected InteractionResult mobInteract(Player j, InteractionHand main) {
			if (main != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
			if (j instanceof ServerPlayer p) for (String t : entityTags()) if (t.startsWith("page_")) Actions.ouvrir(p, t.substring(5));
			return InteractionResult.SUCCESS;
		}

		@Override public boolean hurtServer(ServerLevel l, DamageSource s, float n) { return s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(l, s, n); }

		@Override public boolean isPushable() { return false; }

		@Override public boolean removeWhenFarAway(double d) { return false; }
	}
}
