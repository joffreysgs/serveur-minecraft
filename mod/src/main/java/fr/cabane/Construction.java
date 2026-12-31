package fr.cabane;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Pose dans le monde une construction préparée par constructions/exporter.py. */
final class Construction {
	static void poser(ServerLevel l, String nom, int cx, int cy, int cz) {
		try (InputStream f = new GZIPInputStream(Construction.class.getResourceAsStream("/data/cabane/" + nom + ".gz"))) {
			byte[] b = f.readAllBytes();
			int i = 0;
			while (b[i] != '\n') i++;
			String[] noms = new String(b, 0, i, StandardCharsets.UTF_8).split(",");
			BlockState[] etats = new BlockState[noms.length];
			for (int n = 0; n < noms.length; n++) {
				boolean pendu = noms[n].endsWith("!");
				etats[n] = BuiltInRegistries.BLOCK.getValue(Identifier.parse(pendu ? noms[n].substring(0, noms[n].length() - 1) : noms[n])).defaultBlockState();
				if (pendu) etats[n] = etats[n].setValue(LanternBlock.HANGING, true);
				if (etats[n].hasProperty(LeavesBlock.PERSISTENT)) etats[n] = etats[n].setValue(LeavesBlock.PERSISTENT, true);
			}
			// Sans prévenir les blocs voisins : plus rapide, et l'eau ou la lave reste en place.
			for (i++; i + 3 < b.length; i += 4) l.setBlock(new BlockPos(cx + (b[i] & 255) - 128, cy + (b[i + 1] & 255) - 128, cz + (b[i + 2] & 255) - 128), etats[b[i + 3] & 255], 2 | 16, 0);
		} catch (IOException e) {
			throw new IllegalStateException("La construction " + nom + " est illisible", e);
		}
	}
}
