#!/bin/bash
# essai.sh compiler | serveur | ancienne | joueur : une partie de l'essai, résultat dans rapport/
mkdir -p rapport; cd mod; chmod +x gradlew
case "$1" in
compiler)
./gradlew -q chemin > ../rapport/chemin.txt 2>&1 || { cat ../rapport/chemin.txt; exit 1; }
CP=$(grep -o 'CHEMIN=.*' ../rapport/chemin.txt | cut -d= -f2-); rm ../rapport/chemin.txt
CP="$CP:$(find ~/.gradle/caches .gradle -name 'minecraft-*.jar' | tr '\n' ':')"
for c in client.gui.GuiGraphicsExtractor client.gui.Hud client.gui.Gui client.gui.Font client.gui.screens.Screen client.gui.components.AbstractWidget client.gui.components.EditBox client.gui.components.PlayerTabOverlay client.gui.components.debug.DebugScreenEntryList client.input.MouseButtonEvent client.input.KeyEvent client.multiplayer.ClientLevel world.entity.player.PlayerSkin client.gui.GuiPipeline core.ClientAsset world.level.Level server.dedicated.DedicatedServer client.multiplayer.PlayerInfo client.Options client.Minecraft client.gui.components.toasts.SystemToast client.gui.components.PlayerFaceExtractor client.gui.components.PlayerFaceRenderer client.renderer.RenderPipelines \
 world.item.ToolMaterial world.item.equipment.ArmorMaterial world.item.equipment.ArmorType world.item.Item\$Properties world.level.block.state.BlockBehaviour world.level.block.state.BlockBehaviour\$Properties world.level.block.state.BlockBehaviour\$BlockStateBase world.item.component.CustomData nbt.CompoundTag world.level.storage.loot.LootContext server.level.ServerPlayerGameMode sounds.SoundEvents world.item.equipment.EquipmentAssets world.level.LevelAccessor world.level.ScheduledTickAccess world.effect.MobEffects world.phys.BlockHitResult client.KeyMapping  server.level.ServerPlayer server.players.PlayerList server.level.ServerLevel server.MinecraftServer world.entity.player.Player world.entity.player.Inventory world.entity.LivingEntity world.entity.Entity world.item.ItemStack world.item.BlockItem world.level.block.CropBlock world.level.storage.LevelResource commands.CommandSourceStack server.permissions.LevelBasedPermissionSet server.permissions.PermissionLevel network.chat.Style network.chat.FontDescription world.level.levelgen.structure.templatesystem.StructureTemplateManager world.level.GameType world.entity.Relative core.registries.BuiltInRegistries tags.BlockTags world.food.FoodData  resources.Identifier; do
  javap -protected -cp "$CP" net.minecraft.$c > ../rapport/$c.txt 2>&1
done
# Le détail des méthodes que nos mixins modifient.
for c in world.entity.player.Player world.entity.LivingEntity world.food.FoodData world.entity.projectile.FishingHook world.entity.projectile.throwableitemprojectile.Snowball world.entity.projectile.throwableitemprojectile.ThrownEgg client.renderer.FirstPersonHandsAndItemsRenderer world.item.component.BlocksAttacks world.item.component.ItemAttributeModifiers core.component.DataComponentMap\$Builder world.item.Item world.entity.Entity client.Minecraft; do
  javap -p -c -cp "$CP" net.minecraft.$c > "../rapport/detail-$c.txt" 2>&1
done
echo "$CP" | tr ':' '\n' > ../rapport/cp.txt
bash signatures.sh "$CP" ../rapport

timeout 900 ./gradlew build --console=plain > ../rapport/compilation.txt 2>&1; R=$?
tail -c 60000 ../rapport/compilation.txt > ../rapport/c && mv ../rapport/c ../rapport/compilation.txt
exit $R;;
serveur)
# Le vrai serveur, avec tous les mods, installé par notre programme. mod/commandes.txt y est tapé une fois prêt.
cd ..; mkdir -p /tmp/srv serveur/launchers; cp /tmp/jar/cabane-1.0.0.jar pack/cabane.jar; : > serveur/launchers/launcher.exe; : > serveur/launchers/launcher-mac
go build -o /tmp/srv/Serveur ./serveur || exit 1
C="$PWD/mod/commandes.txt"; D="$PWD/rapport"; cd /tmp/srv; : > sortie.txt
{ printf 'La Cabane\nTesteur\noui\n'; for i in $(seq 150); do sleep 2; grep -q 'Serveur pr' sortie.txt && break; grep -q 'proceed with server load\|crash report' sortie.txt && pkill java; pgrep java > /dev/null || [ $i -lt 40 ] || break; done
  sleep 5; grep -q 'Serveur pr' sortie.txt && while IFS= read -r l; do printf '%s\n' "$l"; sleep 1.5; done < "$C"; sleep 5; echo stop; sleep 20; echo; } | timeout 480 ./Serveur > sortie.txt 2>&1
R=$?; printf '\ncode %s\n' $R >> sortie.txt; tail -c 90000 sortie.txt > "$D/serveur.txt"; cp world/cabane.json "$D/" 2>/dev/null; cp -r crash-reports "$D/" 2>/dev/null
grep -q 'Serveur pr' sortie.txt && grep -q 'le du spawn construite' sortie.txt && ! grep -v ClassNotFound sortie.txt | grep -qE 'Exception|Encountered an unexpected|Unknown or incomplete' && [ $R = 0 ];;
ancienne)
# Une carte née en version 5, puis mise à jour : gardée telle quelle, remplacée par une neuve, puis par celle de la bêta.
cd ..; D="$PWD/rapport"; mkdir -p /tmp/srv
(cd v5/mod && chmod +x gradlew && timeout 600 ./gradlew build -x test --console=plain > "$D/v5.txt" 2>&1 && cp build/libs/cabane-1.0.0.jar ../pack/cabane.jar) || exit 1
cp /tmp/jar/cabane-1.0.0.jar pack/cabane.jar
for d in v5 .; do (cd $d; mkdir -p serveur/launchers; : > serveur/launchers/launcher.exe; : > serveur/launchers/launcher-mac; go build -o /tmp/srv/Serveur$([ $d = . ] && echo 6 || echo 5) ./serveur) || exit 1; done
cd /tmp/srv
jouer() { # version, réponses, nom du rapport
  : > sortie.txt
  { printf "$2"; for i in $(seq 100); do sleep 2; grep -q 'Serveur pr' sortie.txt && break; done; sleep 5; echo stop; sleep 15; echo; } | timeout 300 ./Serveur$1 > sortie.txt 2>&1; R=$?
  tail -c 40000 sortie.txt > "$D/$3.txt"; cp world/cabane.json "$D/$3.json"
  grep -q 'Serveur pr' sortie.txt && ! grep -v ClassNotFound sortie.txt | grep -qE 'Exception|Encountered an unexpected|Unknown or incomplete' && [ $R = 0 ] || { echo "échec : $3"; exit 1; }
}
rejouer() { jq 'del(.carte_choisie)' config.json > c && mv c config.json; jouer 6 "$1" "$2"; }
jouer 5 'La Cabane\nTesteur\noui\n' 1-v5; jq -e .ile world/cabane.json > /dev/null || exit 1
rejouer '3\n' 2-gardee; jq -e '.ile and (.archipel | not)' world/cabane.json > /dev/null && ! grep -q 'le du spawn construite' sortie.txt || exit 1
rejouer '2\n' 3-neuve; jq -e '.archipel' world/cabane.json > /dev/null && grep -q 'le du spawn construite' sortie.txt && jq -e '.archipel | not' "ancienne carte"*/cabane.json > /dev/null || exit 1
mkdir -p "Hautebrume beta"; cp -r world "Hautebrume beta/"; jq 'del(.archipel)' world/cabane.json > "Hautebrume beta/world/cabane.json"
rejouer '1\n' 4-beta; jq -e '.archipel' world/cabane.json > /dev/null && ! grep -q 'le du spawn construite' sortie.txt;;
joueur)
sudo apt-get update -qq; sudo apt-get install -y -qq mesa-vulkan-drivers xvfb > /dev/null
# Les mêmes mods que les joueurs, pris dans pack.json (Fabric API vient déjà de Gradle).
mkdir -p mods-essai; for v in $(jq -r '.[]|select(.cote!="serveur" and .nom!="fabric-api").version' ../pack/pack.json); do
  u=$(curl -sf https://api.modrinth.com/v2/version/$v | jq -r '([.files[]|select(.primary)]+.files)[0].url'); (cd mods-essai; curl -sfO "$u") || echo "échec $v $u"; done
ls mods-essai > ../rapport/mods.txt
timeout 840 ./gradlew essaiEnJeu --console=plain > ../rapport/jeu.txt 2>&1; R=$?
tail -c 90000 ../rapport/jeu.txt > ../rapport/j && mv ../rapport/j ../rapport/jeu.txt; echo "code $R" >> ../rapport/jeu.txt
sudo find / -xdev -path '*screenshots*' -name '*.png' -newer essai.sh -exec cp {} ../rapport/ \; 2>/dev/null; sudo chown -R $(id -u) ../rapport
exit $R;;
esac
