// Serveur : installe tout à côté de lui-même au premier lancement, puis tient la console du serveur.
package main

import (
	"archive/zip"
	"bufio"
	"embed"
	"encoding/binary"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"io/fs"
	"os"
	"os/exec"
	"os/signal"
	"path/filepath"
	"regexp"
	"runtime"
	"slices"
	"strings"
	"sync"
	"time"

	"survie/pack"
)

//go:embed launchers
var launchers embed.FS

const (
	fichierConfig = "config.json"
	monLauncher   = "Mon launcher.exe"
	garder        = 5
	intervalle    = 6 * time.Hour
)

var pseudoOK = regexp.MustCompile(`^[A-Za-z0-9_]{3,16}$`)

type config struct {
	pack.Config
	Pseudo string `json:"pseudo"`
	RamGo  int    `json:"ram_go"`
	Pret   bool   `json:"premier_demarrage_fait"`
	Carte  bool   `json:"carte_choisie"`
}

func (c config) sauver() error {
	b, _ := json.MarshalIndent(c, "", "  ")
	return os.WriteFile(fichierConfig, b, 0o644)
}

func main() {
	if exe, err := os.Executable(); err == nil {
		fait, err := pack.MettreAJour(exe, pack.NomServeur(), nil)
		if err != nil {
			fmt.Println("Mise à jour impossible, je continue avec cette version :", err)
		}
		if fait {
			fmt.Println("Nouvelle version installée, je redémarre.")
			if err := pack.Relancer(exe); err != nil {
				os.Exit(1)
			}
			return
		}
	}
	fmt.Println(strings.TrimSpace("Serveur Minecraft, version " + pack.Version + " " + pack.Canal))
	entree := bufio.NewReader(os.Stdin)
	err := lancer(entree)
	if err != nil {
		fmt.Println("\nERREUR :", err)
	}
	fmt.Print("\nAppuie sur Entrée pour fermer.")
	entree.ReadString('\n')
	if err != nil {
		os.Exit(1)
	}
}

func lancer(entree *bufio.Reader) error {
	exe, err := os.Executable()
	if err != nil {
		return err
	}
	ici := filepath.Dir(exe)
	if pack.Canal != "" {
		// Une préversion a son propre dossier : posée à côté du vrai serveur, elle ne touche ni à son monde ni à ses réglages.
		ici = filepath.Join(ici, "Hautebrume "+pack.Canal)
		if err := os.MkdirAll(ici, 0o755); err != nil {
			return err
		}
	}
	if err := os.Chdir(ici); err != nil {
		return err
	}
	c, err := configurer(entree)
	if err != nil {
		return err
	}
	if err := choisirCarte(entree, &c); err != nil {
		return err
	}
	fmt.Println("\nVérification des fichiers (le premier lancement télécharge environ 200 Mo)...")
	java, err := installerJava()
	if err != nil {
		return err
	}
	jar := fmt.Sprintf("fabric-%s-%s.jar", pack.MC, pack.Loader)
	if _, err := os.Stat(jar); err != nil {
		u := fmt.Sprintf("%s/v2/versions/loader/%s/%s/%s/server/jar", pack.Fabric, pack.MC, pack.Loader, pack.Installer)
		if err := pack.Telecharger(u, jar, ""); err != nil {
			return err
		}
	}
	err = pack.InstallerMods("mods", "serveur", func(f, t int, n string) {
		if n != "" {
			fmt.Printf("  mod %d/%d : %s\n", f+1, t, n)
		}
	})
	if err != nil {
		return err
	}
	if err := ecrireProprietes(c); err != nil {
		return err
	}
	if err := retirerAncienMenu(); err != nil {
		return err
	}
	// Un launcher ouvert est verrouillé par Windows : ça ne doit pas empêcher le serveur de démarrer.
	if err := launcherWindows(monLauncher, pack.Config{Nom: c.Nom, Adresse: "localhost"}); err != nil {
		fmt.Println("Launcher non mis à jour :", err)
	}
	if c.Adresse != "" {
		if err := genererLaunchers(c.Config); err != nil {
			fmt.Println("Launchers non mis à jour :", err)
		}
	}
	if err := sauvegarder(); err != nil {
		return fmt.Errorf("sauvegarde : %w", err)
	}
	return tourner(entree, c, java, jar)
}

func demander(e *bufio.Reader, question string, ok func(string) bool) (string, error) {
	for {
		fmt.Print(question)
		l, err := e.ReadString('\n')
		if l = strings.TrimSpace(l); ok(l) {
			return l, nil
		}
		if err != nil {
			return "", err
		}
		fmt.Println("  Réponse non valide, réessaie.")
	}
}

func configurer(e *bufio.Reader) (c config, err error) {
	b, err := os.ReadFile(fichierConfig)
	if err == nil {
		if err = json.Unmarshal(b, &c); err != nil {
			return c, fmt.Errorf("%s est mal écrit : %w", fichierConfig, err)
		}
		if c.RamGo < 2 {
			return c, errors.New("ram_go doit valoir au moins 2 dans " + fichierConfig)
		}
		if c.Adresse != "" && !pack.AdresseValide(c.Adresse) {
			return c, errors.New("adresse invalide dans " + fichierConfig)
		}
		return c, nil
	}
	if !errors.Is(err, fs.ErrNotExist) {
		return c, err
	}
	fmt.Print("Première installation. Trois questions et c'est parti.\n\n")
	if c.Nom, err = demander(e, "Nom du serveur (Entrée pour Hautebrume) : ", func(s string) bool { return len(s) <= 40 }); err != nil {
		return
	}
	if c.Nom == "" {
		c.Nom = "Hautebrume"
	}
	if c.Pseudo, err = demander(e, "Ton pseudo Minecraft exact (il deviendra administrateur) : ", pseudoOK.MatchString); err != nil {
		return
	}
	fmt.Println("\nMinecraft demande d'accepter son contrat : https://aka.ms/MinecraftEULA")
	r, err := demander(e, "L'acceptes-tu ? (oui/non) : ", func(s string) bool { s = strings.ToLower(s); return s == "oui" || s == "non" })
	if err != nil {
		return c, err
	}
	if strings.EqualFold(r, "non") {
		return c, errors.New("impossible de lancer un serveur Minecraft sans accepter ce contrat")
	}
	if err = os.WriteFile("eula.txt", []byte("eula=true\n"), 0o644); err != nil {
		return
	}
	c.RamGo = ramConseillee(memoireGo())
	return c, c.sauver()
}

// choisirCarte : une carte d'avant Hautebrume n'a pas le nouveau spawn. On demande une seule fois laquelle utiliser, et rien n'est effacé.
func choisirCarte(e *bufio.Reader, c *config) error {
	if c.Carte || pack.Canal != "" {
		return nil
	}
	if _, err := os.Stat("world"); err == nil {
		beta := filepath.Join("Hautebrume beta", "world")
		reponses, un := "123", "celle de la bêta, avec tout ce que vous y avez fait. Arrête d'abord son serveur avec stop"
		if _, err := os.Stat(filepath.Join(beta, "level.dat")); err != nil {
			reponses, un = "23", "celle de la bêta : introuvable. Il faut que Serveur.exe soit à côté du dossier « Hautebrume beta »"
		}
		fmt.Print("\nVoici Hautebrume : nouveau spawn, nouveaux boss, nouvelles Cryptes.\n" +
			"Quelle carte veux-tu utiliser ? Aucune n'est effacée.\n" +
			"  1  " + un + "\n" +
			"  2  une carte toute neuve\n" +
			"  3  ta carte actuelle, sans le nouveau spawn. Tu pourras l'ajouter en jeu avec /creerspawn\n")
		r, err := demander(e, "Ton choix : ", func(s string) bool { return len(s) == 1 && strings.Contains(reponses, s) })
		if err != nil {
			return err
		}
		if r == "1" {
			if err := os.RemoveAll("world.part"); err != nil {
				return err
			}
			// Un serveur encore allumé verrouille sa carte : la copie échoue et rien n'a bougé.
			if err := os.CopyFS("world.part", os.DirFS(beta)); err != nil {
				return fmt.Errorf("la carte de la bêta n'a pas pu être copiée, arrête son serveur avec stop puis réessaie : %w", err)
			}
		}
		if r != "3" {
			ancienne := "ancienne carte " + time.Now().Format("2006-01-02 15h04m05")
			if err := os.Rename("world", ancienne); err != nil {
				return err
			}
			if r == "1" {
				if err := os.Rename("world.part", "world"); err != nil {
					return errors.Join(err, os.Rename(ancienne, "world"))
				}
			}
			fmt.Println("Ton ancienne carte est rangée dans le dossier «", ancienne, "».")
		}
	} else if !errors.Is(err, fs.ErrNotExist) {
		return err
	}
	c.Carte = true
	return c.sauver()
}

// ramConseillee laisse de quoi jouer sur le même PC.
func ramConseillee(total int) int { return min(max(total/3, 3), 6) }

func ecrireProprietes(c config) error {
	if _, err := os.Stat("server.properties"); err == nil {
		return nil
	}
	motd := strings.NewReplacer(`\`, `\\`, "\n", " ").Replace(c.Nom)
	return os.WriteFile("server.properties", []byte("motd="+motd+`
online-mode=true
white-list=true
enforce-whitelist=true
difficulty=normal
gamemode=survival
max-players=10
view-distance=8
simulation-distance=6
spawn-protection=0
`), 0o644)
}

func installerJava() (string, error) {
	if runtime.GOOS != "windows" {
		return exec.LookPath("java")
	}
	java := filepath.Join("java", "bin", "java.exe")
	if _, err := os.Stat(java); err == nil {
		return filepath.Abs(java)
	}
	fmt.Println("  Java 25")
	b, err := pack.Lire("https://api.adoptium.net/v3/assets/latest/25/hotspot?architecture=x64&image_type=jre&os=windows&vendor=eclipse")
	if err != nil {
		return "", fmt.Errorf("Java : %w", err)
	}
	var a []struct {
		Binary struct {
			Package struct{ Link, Checksum string }
		}
	}
	if err := json.Unmarshal(b, &a); err != nil || len(a) == 0 || len(a[0].Binary.Package.Checksum) != 64 {
		return "", errors.New("Java 25 introuvable chez Adoptium")
	}
	p := a[0].Binary.Package
	if err := pack.Telecharger(p.Link, "java.zip", p.Checksum); err != nil {
		return "", err
	}
	os.RemoveAll("java.part")
	if err := decompresser("java.zip", "java.part"); err != nil {
		return "", err
	}
	if err := os.Rename("java.part", "java"); err != nil {
		return "", err
	}
	os.Remove("java.zip")
	return filepath.Abs(java)
}

// decompresser retire le premier dossier de l'archive.
func decompresser(src, dest string) error {
	z, err := zip.OpenReader(src)
	if err != nil {
		return err
	}
	defer z.Close()
	for _, f := range z.File {
		_, nom, _ := strings.Cut(f.Name, "/")
		if nom == "" || f.FileInfo().IsDir() {
			continue
		}
		if !filepath.IsLocal(nom) {
			return errors.New("archive suspecte : " + f.Name)
		}
		p := filepath.Join(dest, nom)
		if err := os.MkdirAll(filepath.Dir(p), 0o755); err != nil {
			return err
		}
		r, err := f.Open()
		if err != nil {
			return err
		}
		w, err := os.Create(p)
		if err == nil {
			_, err = io.Copy(w, r)
			err = errors.Join(err, w.Close())
		}
		r.Close()
		if err != nil {
			return err
		}
	}
	return nil
}

// retirerAncienMenu enlève les fichiers du premier menu /ff, remplacé par le mod maison.
func retirerAncienMenu() error {
	return errors.Join(os.RemoveAll(filepath.Join("world", "datapacks", "ff")),
		os.RemoveAll(filepath.Join("config", "melius-commands", "commands", "ff.json")),
		os.RemoveAll(filepath.Join("config", "melius-commands", "modifiers", "ff.json")))
}

// launcherWindows écrit le launcher avec sa config collée à la fin.
func launcherWindows(dest string, c pack.Config) error {
	b, err := launchers.ReadFile("launchers/launcher.exe")
	if err != nil {
		return err
	}
	conf, _ := json.Marshal(c)
	b = append(slices.Clone(b), conf...)
	b = binary.LittleEndian.AppendUint32(b, uint32(len(conf)))
	return os.WriteFile(dest, append(b, "SURVIECF"...), 0o755)
}

// genererLaunchers prépare les deux fichiers à envoyer aux joueurs, avec le nom et l'adresse dedans.
func genererLaunchers(c pack.Config) error {
	const dir = "Pour tes amis"
	if err := os.MkdirAll(dir, 0o755); err != nil {
		return err
	}
	if err := launcherWindows(filepath.Join(dir, "Launcher Windows.exe"), c); err != nil {
		return err
	}
	conf, _ := json.Marshal(c)
	mac, err := launchers.ReadFile("launchers/launcher-mac")
	if err != nil {
		return err
	}
	plist, err := launchers.ReadFile("launchers/Info.plist")
	if err != nil {
		return err
	}
	f, err := os.Create(filepath.Join(dir, "Launcher Mac.zip"))
	if err != nil {
		return err
	}
	z := zip.NewWriter(f)
	for _, x := range []struct {
		nom  string
		mode fs.FileMode
		b    []byte
	}{{"Info.plist", 0o644, plist}, {"MacOS/launcher", 0o755, mac}, {"Resources/serveur.json", 0o644, conf}} {
		h := &zip.FileHeader{Name: "Launcher.app/Contents/" + x.nom, Method: zip.Deflate}
		h.SetMode(x.mode)
		w, e := z.CreateHeader(h)
		if e == nil {
			_, e = w.Write(x.b)
		}
		err = errors.Join(err, e)
	}
	return errors.Join(err, z.Close(), f.Close())
}

// sauvegarder zippe le monde et les réglages, et garde les dernières archives.
func sauvegarder() error {
	if _, err := os.Stat("world"); errors.Is(err, fs.ErrNotExist) {
		return nil
	}
	if err := os.MkdirAll("sauvegardes", 0o755); err != nil {
		return err
	}
	dest := filepath.Join("sauvegardes", time.Now().Format("2006-01-02_15h04m05")+".zip")
	f, err := os.Create(dest + ".part")
	if err != nil {
		return err
	}
	z := zip.NewWriter(f)
	for _, racine := range []string{"world", "config", "server.properties", "ops.json", "whitelist.json", "banned-players.json", "banhammer-sqlite.db"} {
		err = errors.Join(err, filepath.WalkDir(racine, func(p string, d fs.DirEntry, e error) error {
			if errors.Is(e, fs.ErrNotExist) {
				return nil // absent, ou fichier temporaire effacé par le serveur entre-temps
			}
			if e != nil || d.IsDir() || d.Name() == "session.lock" { // verrouillé par le serveur
				return e
			}
			r, e := os.Open(p)
			if errors.Is(e, fs.ErrNotExist) {
				return nil
			}
			if e != nil {
				return e
			}
			defer r.Close()
			w, e := z.Create(filepath.ToSlash(p))
			if e == nil {
				_, e = io.Copy(w, r)
			}
			return e
		}))
	}
	if err = errors.Join(err, z.Close(), f.Close()); err != nil {
		os.Remove(dest + ".part")
		return err
	}
	if err := os.Rename(dest+".part", dest); err != nil {
		return err
	}
	l, _ := filepath.Glob(filepath.Join("sauvegardes", "20*.zip")) // trié par nom, donc par date
	for len(l) > garder {
		if err := os.Remove(l[0]); err != nil {
			return err
		}
		l = l[1:]
	}
	fmt.Println("Sauvegarde faite :", dest)
	return nil
}

const aideTunnel = `
Pour que tes amis puissent te rejoindre (une seule fois) :
  1. Va sur https://playit.gg, crée un compte et installe leur programme Windows.
  2. Crée un tunnel « Minecraft Java » vers le port local 25565.
  3. Copie l'adresse obtenue et tape ici :   adresse xxxx.joinmc.link
Les launchers à envoyer à tes amis apparaîtront dans le dossier « Pour tes amis ».
`

const aide = `
  adresse <adresse>          définit l'adresse publique et refait les launchers
  sauvegarde                 sauvegarde tout de suite
  whitelist add <pseudo>     autorise un joueur
  modo <pseudo>              donne le grade Modo et le menu /ff (le joueur doit être déjà venu)
  grade <pseudo> <grade>     fondateur, admin, modo, batisseur, habitue ou joueur
  stop                       arrête proprement le serveur
`

func tourner(entree *bufio.Reader, c config, java, jar string) error {
	ram := fmt.Sprintf("%dG", c.RamGo)
	cmd := exec.Command(java, "-Xms1G", "-Xmx"+ram, "-Dstdout.encoding=UTF-8", "-jar", jar, "nogui")
	cmd.Stderr = os.Stderr
	sortie, err := cmd.StdoutPipe()
	if err != nil {
		return err
	}
	stdin, err := cmd.StdinPipe()
	if err != nil {
		return err
	}
	// Ctrl+C sert souvent à copier du texte : il ne doit pas couper la partie des joueurs.
	isoler(cmd)
	ctrlC := make(chan os.Signal, 1)
	signal.Notify(ctrlC, os.Interrupt)
	go func() {
		for range ctrlC {
			fmt.Println("\nLe serveur continue. Pour l'arrêter, tape : stop")
		}
	}()
	fmt.Printf("\nDémarrage avec %d Go de mémoire...\n", c.RamGo)
	if err := cmd.Start(); err != nil {
		return err
	}

	var verrou sync.Mutex
	envoyer := func(l ...string) {
		verrou.Lock()
		defer verrou.Unlock()
		for _, x := range l {
			fmt.Fprintln(stdin, x)
		}
	}
	modifier := func(f func()) error {
		verrou.Lock()
		defer verrou.Unlock()
		f()
		return c.sauver()
	}
	pret, ecrit, fini := make(chan bool, 1), make(chan bool, 1), make(chan bool)
	lu := make(chan bool)
	go func() {
		defer close(lu)
		r := bufio.NewReader(sortie)
		for {
			l, err := r.ReadString('\n')
			fmt.Print(l)
			if strings.Contains(l, "]: Done (") {
				signaler(pret)
			}
			if strings.Contains(l, "Saved the game") {
				signaler(ecrit)
			}
			if err != nil {
				return
			}
		}
	}()

	var enCours sync.Mutex
	sauver := func() {
		enCours.Lock()
		defer enCours.Unlock()
		select {
		case <-ecrit:
		default:
		}
		envoyer("save-off", "save-all flush")
		select {
		case <-ecrit:
			if err := sauvegarder(); err != nil {
				fmt.Println("SAUVEGARDE RATÉE :", err)
			}
		case <-time.After(2 * time.Minute):
			fmt.Println("SAUVEGARDE RATÉE : le serveur n'a pas répondu.")
		case <-fini:
			return
		}
		envoyer("save-on")
	}

	go func() {
		select {
		case <-pret:
		case <-fini:
			return
		}
		if !c.Pret {
			envoyer("whitelist add "+c.Pseudo, "op "+c.Pseudo)
			if err := modifier(func() { c.Pret = true }); err != nil {
				fmt.Println(err)
			}
		}
		verrou.Lock()
		sansAdresse := c.Adresse == ""
		verrou.Unlock()
		if sansAdresse {
			fmt.Print(aideTunnel)
		}
		ou := "à côté de Serveur.exe"
		if pack.Canal != "" {
			ou = "dans le dossier « Hautebrume " + pack.Canal + " »"
		}
		fmt.Printf("\nPour jouer sur ce PC : ouvre « %s », %s.\n", monLauncher, ou)
		fmt.Println("Serveur prêt. Tape « aide » pour les commandes utiles.")
		for {
			select {
			case <-time.After(intervalle):
				sauver()
			case <-fini:
				return
			}
		}
	}()

	go func() {
		for {
			l, err := entree.ReadString('\n')
			if err != nil {
				return
			}
			l = strings.TrimSpace(l)
			mot, reste, _ := strings.Cut(l, " ")
			reste = strings.TrimSpace(reste)
			switch mot {
			case "aide":
				fmt.Print(aide)
			case "sauvegarde":
				go sauver()
			case "modo":
				if pseudoOK.MatchString(reste) {
					envoyer("grade " + reste + " modo")
				} else {
					fmt.Println("Exemple : modo Steve")
				}
			case "adresse":
				if !pack.AdresseValide(reste) {
					fmt.Println("Exemple : adresse xxxx.joinmc.link")
					continue
				}
				neuf := pack.Config{Nom: c.Nom, Adresse: reste}
				if err := genererLaunchers(neuf); err != nil {
					fmt.Println("ERREUR :", err)
					continue
				}
				if err := modifier(func() { c.Adresse = reste }); err != nil {
					fmt.Println("ERREUR :", err)
					continue
				}
				fmt.Println("C'est noté. Envoie à tes amis le fichier de leur système, dans « Pour tes amis ».")
			default:
				envoyer(l)
			}
		}
	}()

	<-lu
	err = cmd.Wait()
	close(fini)
	enCours.Lock() // laisse finir une sauvegarde en cours
	if err != nil {
		return fmt.Errorf("le serveur s'est arrêté anormalement (%w). Détails dans logs/latest.log", err)
	}
	fmt.Println("Serveur arrêté, monde enregistré.")
	return nil
}

func signaler(c chan bool) {
	select {
	case c <- true:
	default:
	}
}
