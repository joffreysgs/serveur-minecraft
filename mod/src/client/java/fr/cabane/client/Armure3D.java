package fr.cabane.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Nos quatre armures en volume, portées par les joueurs. Leurs pièces viennent de constructions/modeles3d.py. */
final class Armure3D implements ArmorRenderer {
	private static final Map<EquipmentSlot, String> PIECES = Map.of(EquipmentSlot.HEAD, "casque", EquipmentSlot.CHEST, "plastron", EquipmentSlot.LEGS, "jambieres", EquipmentSlot.FEET, "bottes");

	static void enregistrer() {
		for (String metal : List.of("ambrine", "givrine", "braisite", "astrium")) for (String piece : PIECES.values()) ArmorRenderer.register(c -> new Armure3D(metal), objet(piece + "_" + metal));
		ArmorRenderer.register(c -> new Armure3D("astrium"), objet("plastron_aile"));
	}

	private static Item objet(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("cabane", id)); }

	private final Map<EquipmentSlot, HumanoidModel<HumanoidRenderState>> modeles = new EnumMap<>(EquipmentSlot.class);
	private final Identifier texture, lueur;

	private Armure3D(String metal) {
		JsonObject o = Creature3D.lire("armures/" + metal);
		texture = Identifier.fromNamespaceAndPath("cabane", "textures/entity/armure_" + metal + ".png");
		lueur = o.get("lueur").getAsBoolean() ? Identifier.fromNamespaceAndPath("cabane", "textures/entity/armure_" + metal + "_lueur.png") : null;
		PIECES.forEach((ou, piece) -> modeles.put(ou, new HumanoidModel<>(couche(o, o.getAsJsonObject(piece)))));
	}

	/** Les membres du jeu, vides, chacun avec ses boîtes. */
	private static ModelPart couche(JsonObject o, JsonObject piece) {
		MeshDefinition m = new MeshDefinition();
		PartDefinition r = m.getRoot();
		CubeListBuilder vide = CubeListBuilder.create();
		PartDefinition tete = r.addOrReplaceChild("head", vide, PartPose.ZERO);
		tete.addOrReplaceChild("hat", vide, PartPose.ZERO);
		Map<String, PartDefinition> membres = Map.of("tete", tete, "corps", r.addOrReplaceChild("body", vide, PartPose.ZERO),
			"bras_d", r.addOrReplaceChild("right_arm", vide, PartPose.offset(-5, 2, 0)), "bras_g", r.addOrReplaceChild("left_arm", vide, PartPose.offset(5, 2, 0)),
			"jambe_d", r.addOrReplaceChild("right_leg", vide, PartPose.offset(-1.9f, 12, 0)), "jambe_g", r.addOrReplaceChild("left_leg", vide, PartPose.offset(1.9f, 12, 0)));
		int i = 0;
		for (Map.Entry<String, JsonElement> e : piece.entrySet()) for (JsonElement b : e.getValue().getAsJsonArray()) Creature3D.Modele.boite(membres.get(e.getKey()), "b" + i++, b.getAsJsonArray());
		return LayerDefinition.create(m, o.get("l").getAsInt(), o.get("h").getAsInt()).bakeRoot();
	}

	@Override
	public void render(PoseStack p, SubmitNodeCollector c, ItemStack s, HumanoidRenderState e, EquipmentSlot ou, int lumiere, HumanoidModel<HumanoidRenderState> porteur) {
		HumanoidModel<HumanoidRenderState> m = modeles.get(ou);
		if (m == null) return;
		c.submitModel(m, e, p, RenderTypes.armorCutoutNoCull(texture), lumiere, OverlayTexture.NO_OVERLAY, -1, null, e.outlineColor);
		if (lueur != null) c.submitModel(m, e, p, RenderTypes.eyes(lueur), lumiere, OverlayTexture.NO_OVERLAY, -1, null, 0);
	}
}
