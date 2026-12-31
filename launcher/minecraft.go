package main

import (
	"bytes"
	"encoding/binary"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"strconv"
	"strings"
	"time"

	"survie/pack"
)

func dossierMinecraft() string {
	home, _ := os.UserHomeDir()
	switch runtime.GOOS {
	case "windows":
		return filepath.Join(os.Getenv("APPDATA"), ".minecraft")
	case "darwin":
		return filepath.Join(home, "Library", "Application Support", "minecraft")
	}
	return filepath.Join(home, ".minecraft")
}

func slug(s string) string {
	r := strings.Map(func(c rune) rune {
		if c >= 'a' && c <= 'z' || c >= '0' && c <= '9' {
			return c
		}
		return '-'
	}, strings.ToLower(s))
	if r = strings.Trim(r, "-"); r == "" {
		return "serveur"
	}
	return r
}

// installer ajoute un profil séparé au launcher officiel : le jeu normal de la personne n'est pas modifié.
func installer(mc string, c pack.Config, avance func(int, int, string)) error {
	var profils []string
	for _, n := range []string{"launcher_profiles.json", "launcher_profiles_microsoft_store.json"} {
		if _, err := os.Stat(filepath.Join(mc, n)); err == nil {
			profils = append(profils, filepath.Join(mc, n))
		}
	}
	if len(profils) == 0 {
		return errors.New("Je ne trouve pas Minecraft. Installe le launcher officiel, ouvre-le une fois en te connectant, puis réessaie.")
	}
	cle := "survie-" + pack.Canal + slug(c.Nom)
	jeu := filepath.Join(mc, cle)
	if err := pack.InstallerMods(filepath.Join(jeu, "mods"), "client", avance); err != nil {
		return err
	}

	brut, err := pack.Lire(fmt.Sprintf("%s/v2/versions/loader/%s/%s/profile/json", pack.Fabric, pack.MC, pack.Loader))
	if err != nil {
		return fmt.Errorf("Fabric : %w", err)
	}
	var version map[string]any
	if err := json.Unmarshal(brut, &version); err != nil {
		return err
	}
	args, ok := version["arguments"].(map[string]any)
	if !ok {
		return errors.New("Fabric a renvoyé un profil inattendu")
	}
	id := cle + "-" + pack.MC
	version["id"] = id
	duJeu, _ := args["game"].([]any)
	args["game"] = append(duJeu, "--quickPlayMultiplayer", c.Adresse)
	dv := filepath.Join(mc, "versions", id)
	if err := os.MkdirAll(dv, 0o755); err != nil {
		return err
	}
	if err := ecrireJSON(filepath.Join(dv, id+".json"), version); err != nil {
		return err
	}

	// Réglages (touches, volume, langue) repris du jeu normal la première fois.
	options := filepath.Join(jeu, "options.txt")
	if _, err := os.Stat(options); errors.Is(err, os.ErrNotExist) {
		if b, err := os.ReadFile(filepath.Join(mc, "options.txt")); err == nil {
			_ = os.WriteFile(options, b, 0o644)
		}
	}
	if err := listerServeur(filepath.Join(jeu, "servers.dat"), filepath.Join(jeu, ".adresse"), c); err != nil {
		return err
	}
	for _, p := range profils {
		if err := ajouterProfil(p, cle, id, jeu, c.Nom); err != nil {
			return err
		}
	}
	return nil
}

func ecrireJSON(chemin string, v any) error {
	b, err := json.MarshalIndent(v, "", "  ")
	if err != nil {
		return err
	}
	if err := os.WriteFile(chemin+".tmp", b, 0o644); err != nil {
		return err
	}
	return os.Rename(chemin+".tmp", chemin)
}

func ajouterProfil(chemin, cle, version, jeu, nom string) error {
	b, err := os.ReadFile(chemin)
	if err != nil {
		return err
	}
	var racine map[string]any
	d := json.NewDecoder(bytes.NewReader(b))
	d.UseNumber()
	if err := d.Decode(&racine); err != nil {
		return fmt.Errorf("%s est illisible : %w", filepath.Base(chemin), err)
	}
	profils, _ := racine["profiles"].(map[string]any)
	if profils == nil {
		profils = map[string]any{}
		racine["profiles"] = profils
	}
	p, _ := profils[cle].(map[string]any)
	maintenant := time.Now().UTC().Format("2006-01-02T15:04:05.000Z")
	if p == nil {
		p = map[string]any{"created": maintenant, "javaArgs": "-Xmx4G", "icon": "Campfire", "type": "custom"}
		profils[cle] = p
	}
	// Les menus se lisent mieux ainsi que dans les 854 sur 480 de Minecraft. Une taille déjà choisie est gardée.
	if p["resolution"] == nil {
		p["resolution"] = map[string]any{"width": 1280, "height": 720}
	}
	p["name"], p["gameDir"], p["lastVersionId"], p["lastUsed"] = nom, jeu, version, maintenant
	if err := os.WriteFile(chemin+".sauvegarde", b, 0o600); err != nil {
		return err
	}
	return ecrireJSON(chemin, racine)
}

// listerServeur écrit servers.dat (NBT) seulement si l'adresse a changé, pour garder les ajouts de la personne.
func listerServeur(chemin, marque string, c pack.Config) error {
	if b, err := os.ReadFile(marque); err == nil && string(b) == c.Adresse {
		return nil
	}
	var o bytes.Buffer
	str := func(s string) {
		binary.Write(&o, binary.BigEndian, uint16(len(s)))
		o.WriteString(s)
	}
	o.WriteByte(10)
	str("")
	o.WriteByte(9)
	str("servers")
	o.WriteByte(10)
	binary.Write(&o, binary.BigEndian, int32(1))
	for _, kv := range [][2]string{{"name", c.Nom}, {"ip", c.Adresse}} {
		o.WriteByte(8)
		str(kv[0])
		str(kv[1])
	}
	o.Write([]byte{0, 0})
	if err := os.WriteFile(chemin, o.Bytes(), 0o644); err != nil {
		return err
	}
	return os.WriteFile(marque, []byte(c.Adresse), 0o644)
}

func ouvrirLauncher() error {
	switch runtime.GOOS {
	case "windows":
		for _, p := range []string{
			filepath.Join(os.Getenv("ProgramFiles(x86)"), "Minecraft Launcher", "MinecraftLauncher.exe"),
			`C:\XboxGames\Minecraft Launcher\Content\Minecraft.exe`,
		} {
			if _, err := os.Stat(p); err == nil {
				return exec.Command(p).Start()
			}
		}
		return exec.Command("explorer.exe", `shell:AppsFolder\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft`).Start()
	case "darwin":
		return exec.Command("open", "-a", "Minecraft").Run()
	}
	return exec.Command("minecraft-launcher").Start()
}

type etat struct {
	EnLigne bool     `json:"enLigne"`
	Joueurs int      `json:"joueurs"`
	Max     int      `json:"max"`
	Noms    []string `json:"noms"`
}

// interroger demande l'état du serveur avec le protocole « server list ping ».
func interroger(adresse string) (e etat) {
	hote, port, err := net.SplitHostPort(adresse)
	if err != nil {
		hote, port = adresse, "25565"
		if _, srv, err := net.LookupSRV("minecraft", "tcp", hote); err == nil && len(srv) > 0 {
			hote, port = strings.TrimSuffix(srv[0].Target, "."), strconv.Itoa(int(srv[0].Port))
		}
	}
	cx, err := net.DialTimeout("tcp", net.JoinHostPort(hote, port), 5*time.Second)
	if err != nil {
		return
	}
	defer cx.Close()
	cx.SetDeadline(time.Now().Add(5 * time.Second))
	n, _ := strconv.Atoi(port)
	p := binary.AppendUvarint([]byte{0}, 0xFFFFFFFF) // protocole -1 : simple demande d'état
	p = binary.AppendUvarint(p, uint64(len(hote)))
	p = append(p, hote...)
	p = append(p, byte(n>>8), byte(n), 1)
	cx.Write(append(append(binary.AppendUvarint(nil, uint64(len(p))), p...), 1, 0))

	r := &octets{cx}
	binary.ReadUvarint(r)
	binary.ReadUvarint(r)
	taille, err := binary.ReadUvarint(r)
	if err != nil || taille > 1<<20 {
		return
	}
	b := make([]byte, taille)
	if _, err := io.ReadFull(cx, b); err != nil {
		return
	}
	var s struct {
		Players struct {
			Online, Max int
			Sample      []struct{ Name string }
		}
	}
	if json.Unmarshal(b, &s) != nil {
		return
	}
	e = etat{EnLigne: true, Joueurs: s.Players.Online, Max: s.Players.Max}
	for _, j := range s.Players.Sample {
		e.Noms = append(e.Noms, j.Name)
	}
	return
}

type octets struct{ io.Reader }

func (o *octets) ReadByte() (byte, error) {
	var b [1]byte
	_, err := io.ReadFull(o, b[:])
	return b[0], err
}
