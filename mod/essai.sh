#!/bin/bash
mkdir -p rapport; cd mod; chmod +x gradlew
./gradlew -q chemin > ../rapport/chemin.txt 2>&1 || { cat ../rapport/chemin.txt; exit 1; }
CP=$(grep -o 'CHEMIN=.*' ../rapport/chemin.txt | cut -d= -f2-); rm ../rapport/chemin.txt
CP="$CP:$(find ~/.gradle/caches .gradle -name 'minecraft-*.jar' | tr '\n' ':')"
for c in client.gui.GuiGraphicsExtractor client.gui.Hud client.gui.Gui client.gui.Font client.gui.screens.Screen client.gui.components.AbstractWidget client.gui.components.EditBox client.gui.components.PlayerTabOverlay client.gui.components.debug.DebugScreenEntryList client.input.MouseButtonEvent client.input.KeyEvent client.multiplayer.ClientLevel world.entity.player.PlayerSkin client.gui.GuiPipeline core.ClientAsset world.level.Level server.dedicated.DedicatedServer client.multiplayer.PlayerInfo client.Options client.Minecraft client.gui.components.toasts.SystemToast client.gui.components.PlayerFaceExtractor client.gui.components.PlayerFaceRenderer client.renderer.RenderPipelines \
 server.level.ServerPlayer server.players.PlayerList server.level.ServerLevel server.MinecraftServer world.entity.player.Player world.entity.player.Inventory world.entity.LivingEntity world.entity.Entity world.item.ItemStack world.item.BlockItem world.level.block.CropBlock world.level.storage.LevelResource commands.CommandSourceStack server.permissions.LevelBasedPermissionSet server.permissions.PermissionLevel network.chat.Style network.chat.FontDescription world.level.GameType world.entity.Relative core.registries.BuiltInRegistries tags.BlockTags world.food.FoodData  resources.Identifier; do
  javap -protected -cp "$CP" net.minecraft.$c > ../rapport/$c.txt 2>&1
done
echo "$CP" | tr ':' '\n' > ../rapport/cp.txt
jar tf "$(echo "$CP" | tr ':' '\n' | grep -m1 'minecraft-client')" 2>/dev/null | grep -iE 'face|taboverlay|TabList' > ../rapport/recherche.txt

./gradlew build --console=plain > ../rapport/compilation.txt 2>&1 || { tail -c 60000 ../rapport/compilation.txt > ../rapport/c && mv ../rapport/c ../rapport/compilation.txt; exit 1; }
cp build/libs/*.jar ../rapport/ 2>/dev/null

# Le vrai serveur, avec tous les mods, installé par notre programme.
( cd ..; cp mod/build/libs/cabane-1.0.0.jar pack/cabane.jar; : > serveur/launchers/launcher.exe; : > serveur/launchers/launcher-mac
  mkdir -p /tmp/srv && go build -o /tmp/srv/Serveur ./serveur && cd /tmp/srv
  { printf 'La Cabane\nTesteur\noui\n'; for i in $(seq 200); do sleep 2; grep -q 'Serveur pr' sortie.txt 2>/dev/null && break; done
    sleep 8; printf 'grade Testeur modo\nadresse exemple.joinmc.link\nsauvegarde\nlocate structure #mvs:x\n'; sleep 20; echo stop; sleep 30; echo; } | timeout 600 ./Serveur > sortie.txt 2>&1
  echo "code $?" >> sortie.txt; tail -c 60000 sortie.txt > "$OLDPWD/rapport/serveur.txt" )

xvfb-run -a ./gradlew runClientGameTest --console=plain > ../rapport/jeu.txt 2>&1; R=$?
tail -c 80000 ../rapport/jeu.txt > ../rapport/j && mv ../rapport/j ../rapport/jeu.txt
find . -path '*screenshots*' -name '*.png' -exec cp {} ../rapport/ \;
exit $R
