#!/bin/sh
# Produit dist/ : Serveur.exe (Windows x64, launchers inclus) et les launchers seuls pour leur mise à jour.
set -e
cd "$(dirname "$0")"
mkdir -p dist
export CGO_ENABLED=0
L=serveur/launchers
if [ -d mod ] && [ -z "$SANS_MOD" ]; then (cd mod && ./gradlew build -x test --console=plain) && cp mod/build/libs/cabane-1.0.0.jar pack/cabane.jar; fi
GOOS=windows GOARCH=amd64 go build -trimpath -ldflags "-s -w -X survie/pack.Version=${VERSION:-0} -X survie/pack.Canal=$CANAL -H windowsgui" -o $L/launcher.exe ./launcher
GOOS=darwin GOARCH=arm64 go build -trimpath -ldflags "-s -w -X survie/pack.Version=${VERSION:-0} -X survie/pack.Canal=$CANAL" -o dist/arm ./launcher
GOOS=darwin GOARCH=amd64 go build -trimpath -ldflags "-s -w -X survie/pack.Version=${VERSION:-0} -X survie/pack.Canal=$CANAL" -o dist/intel ./launcher
python3 - $L/launcher-mac <<'P'
# Binaire universel : un en-tête, puis les deux versions alignées sur 16 Ko.
import struct, sys
parts = [(0x01000007, 3, open("dist/intel", "rb").read()), (0x0100000C, 0, open("dist/arm", "rb").read())]
out = struct.pack(">II", 0xCAFEBABE, 2); off = 1 << 14; corps = b""
for cpu, sub, b in parts:
    out += struct.pack(">IIIII", cpu, sub, off, len(b), 14)
    pad = -len(b) % (1 << 14); corps += b + b"\0" * pad; off += len(b) + pad
open(sys.argv[1], "wb").write(out.ljust(1 << 14, b"\0") + corps)
P
rm dist/arm dist/intel
node icone/icone.mjs $L/launcher.exe "Launcher Minecraft"
go vet ./... && go test ./...
GOOS=windows GOARCH=amd64 go build -trimpath -ldflags "-s -w -X survie/pack.Version=${VERSION:-0} -X survie/pack.Canal=$CANAL" -o dist/Serveur.exe ./serveur
node icone/icone.mjs dist/Serveur.exe "Serveur Minecraft"
cp $L/launcher.exe $L/launcher-mac dist/
ls -la dist
