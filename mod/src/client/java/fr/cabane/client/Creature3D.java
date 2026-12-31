package fr.cabane.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import fr.cabane.Creatures;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/** Dessine nos créatures à partir des modèles écrits par constructions/modeles3d.py. */
final class Creature3D extends MobRenderer<Mob, Creature3D.Etat, Creature3D.Modele> {
	static final class Etat extends LivingEntityRenderState { float coup; }

	static void enregistrer() { Creatures.TYPES.forEach(Creature3D::dessinateur); }

	private static <T extends Mob> void dessinateur(String nom, EntityType<T> type) {
		@SuppressWarnings("unchecked") // un seul dessinateur pour tous les genres de Mob
		EntityType<Mob> t = (EntityType<Mob>) type;
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER_PROVIDER, t, c -> new Creature3D(c, nom, lire(nom)));
	}

	private static JsonObject lire(String nom) {
		try (Reader r = new InputStreamReader(Creature3D.class.getResourceAsStream("/assets/cabane/creatures/" + nom + ".json"), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(r).getAsJsonObject();
		} catch (IOException e) { throw new IllegalStateException("Le modèle " + nom + " est illisible", e); }
	}

	private final Identifier texture;

	private Creature3D(EntityRendererProvider.Context c, String nom, JsonObject o) {
		super(c, new Modele(o, nom.equals("araignee"), nom.equals("reine") || nom.equals("spectre")), .6f);
		texture = Identifier.fromNamespaceAndPath("cabane", "textures/entity/" + nom + ".png");
		if (!o.get("lueur").getAsBoolean()) return;
		RenderType lueur = RenderTypes.eyes(Identifier.fromNamespaceAndPath("cabane", "textures/entity/" + nom + "_lueur.png"));
		addLayer(new EyesLayer<>(this) { @Override public RenderType renderType() { return lueur; } });
	}

	@Override public Etat createRenderState() { return new Etat(); }

	@Override public Identifier getTextureLocation(Etat e) { return texture; }

	@Override
	public void extractRenderState(Mob m, Etat e, float t) {
		super.extractRenderState(m, e, t);
		e.coup = m.getSwingAnimation(t);
	}

	/** Un groupe du modèle bouge selon le membre qu'il représente ; « corps » reste fixe. */
	static final class Modele extends EntityModel<Etat> {
		private record Membre(String nom, ModelPart part) {}

		private final List<Membre> membres = new ArrayList<>();
		private final boolean araignee, flotte;

		Modele(JsonObject o, boolean araignee, boolean flotte) {
			super(couche(o).bakeRoot());
			this.araignee = araignee;
			this.flotte = flotte;
			int i = 0;
			for (JsonElement g : o.getAsJsonArray("groupes")) membres.add(new Membre(g.getAsJsonObject().get("nom").getAsString(), root().getChild("g" + i++)));
		}

		static LayerDefinition couche(JsonObject o) {
			MeshDefinition m = new MeshDefinition();
			int i = 0;
			for (JsonElement g : o.getAsJsonArray("groupes")) groupe(m.getRoot(), "g" + i++, g.getAsJsonObject());
			return LayerDefinition.create(m, o.get("l").getAsInt(), o.get("h").getAsInt());
		}

		private static void groupe(PartDefinition racine, String nom, JsonObject g) {
			JsonArray p = g.getAsJsonArray("p");
			PartDefinition d = racine.addOrReplaceChild(nom, CubeListBuilder.create(), PartPose.offset(p.get(0).getAsFloat(), p.get(1).getAsFloat(), p.get(2).getAsFloat()));
			int i = 0;
			for (JsonElement x : g.getAsJsonArray("b")) boite(d, "b" + i++, x.getAsJsonArray());
		}

		/** Centre, taille, rotation, coin dans la texture. */
		static void boite(PartDefinition d, String nom, JsonArray b) {
			float[] v = new float[11];
			for (int k = 0; k < 11; k++) v[k] = b.get(k).getAsFloat();
			d.addOrReplaceChild(nom, CubeListBuilder.create().texOffs((int) v[9], (int) v[10]).addBox(-v[3] / 2, -v[4] / 2, -v[5] / 2, v[3], v[4], v[5]), PartPose.offsetAndRotation(v[0], v[1], v[2], v[6], v[7], v[8]));
		}

		@Override
		public void setupAnim(Etat e) {
			super.setupAnim(e);
			float pas = Mth.cos(e.walkAnimationPos * .6662f) * Math.min(1, e.walkAnimationSpeed), souffle = Mth.sin(e.ageInTicks * .07f), coup = Mth.sin(Mth.sqrt(e.coup) * Mth.PI);
			int i = 0;
			for (Membre m : membres) {
				ModelPart p = m.part;
				switch (m.nom) {
					case "tete" -> { p.yRot += e.yRot * Mth.DEG_TO_RAD * .7f; p.xRot += e.xRot * Mth.DEG_TO_RAD * .7f; }
					case "jambe_d", "patte_g" -> { if (araignee) { p.yRot += pas * .5f * (i++ % 4 < 2 ? 1 : -1); p.zRot += souffle * .02f; } else p.xRot += pas * .7f; }
					case "jambe_g", "patte_d" -> { if (araignee) { p.yRot -= pas * .5f * (i++ % 4 < 2 ? 1 : -1); p.zRot -= souffle * .02f; } else p.xRot -= pas * .7f; }
					case "bras_g" -> { p.xRot += pas * .35f - coup * 1.3f; p.zRot += souffle * .03f; }
					case "bras_d" -> { p.xRot -= pas * .35f + coup * .5f; p.zRot -= souffle * .03f; }
					default -> { }
				}
				if (flotte) p.y += souffle * 1.5f - 2;
			}
		}
	}

	@Override protected void scale(Etat e, PoseStack p) { p.scale(.9375f, .9375f, .9375f); }
}
