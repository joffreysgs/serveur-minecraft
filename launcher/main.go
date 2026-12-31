// Launcher des joueurs : petite page locale, installation des mods, ouverture du launcher officiel.
package main

import (
	"crypto/rand"
	"embed"
	"encoding/binary"
	"encoding/json"
	"errors"
	"fmt"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"sync"
	"time"

	"survie/pack"
)

//go:embed ui.html police.woff2 fond.webp logo.webp
var fichiers embed.FS

const marque = "SURVIECF"

// lireConfig cherche la config collée à la fin du .exe, sinon dans le .app (Mac), sinon à côté.
func lireConfig() (c pack.Config, err error) {
	exe, err := os.Executable()
	if err != nil {
		return c, err
	}
	b, err := os.ReadFile(exe)
	if err != nil {
		return c, err
	}
	if n := len(b); n > 12 && string(b[n-8:]) == marque {
		t := int(binary.LittleEndian.Uint32(b[n-12:]))
		if t > n-12 {
			return c, errors.New("config abîmée")
		}
		b = b[n-12-t : n-12]
	} else {
		d := filepath.Dir(exe)
		if b, err = os.ReadFile(filepath.Join(d, "..", "Resources", "serveur.json")); err != nil {
			if b, err = os.ReadFile(filepath.Join(d, "serveur.json")); err != nil {
				return c, errors.New("Ce launcher n'est relié à aucun serveur. Demande le bon fichier à la personne qui t'invite.")
			}
		}
	}
	if err = json.Unmarshal(b, &c); err == nil && !pack.AdresseValide(c.Adresse) {
		err = errors.New("adresse du serveur invalide")
	}
	return c, err
}

type travail struct {
	sync.Mutex
	Phase  string `json:"phase"` // repos, installation, pret, erreur
	Fait   int    `json:"fait"`
	Total  int    `json:"total"`
	Mod    string `json:"mod"`
	Erreur string `json:"erreur"`
}

func (t *travail) maj(f func()) { t.Lock(); f(); t.Unlock() }

func (t *travail) jouer(c pack.Config) {
	t.maj(func() { t.Phase, t.Fait, t.Total, t.Mod, t.Erreur = "installation", 0, 0, "", "" })
	err := installer(dossierMinecraft(), c, func(f, n int, m string) { t.maj(func() { t.Fait, t.Total, t.Mod = f, n, m }) })
	if err == nil {
		if e := ouvrirLauncher(); e != nil {
			err = errors.New("Tout est installé, mais je n'arrive pas à ouvrir Minecraft. Ouvre-le toi-même et choisis le profil « " + c.Nom + " ».")
		}
	}
	t.maj(func() {
		t.Phase = "pret"
		if err != nil {
			t.Phase, t.Erreur = "erreur", err.Error()
		}
	})
}

func routes(jeton, hote string, c pack.Config, cfgErr error, partis chan<- bool) http.Handler {
	t := &travail{Phase: "repos"}
	if cfgErr != nil {
		t.Phase, t.Erreur = "erreur", cfgErr.Error()
	}
	mux := http.NewServeMux()
	envoyer := func(w http.ResponseWriter, v any) {
		w.Header().Set("Content-Type", "application/json")
		json.NewEncoder(w).Encode(v)
	}
	mux.HandleFunc("GET /"+jeton+"/{$}", func(w http.ResponseWriter, r *http.Request) {
		b, _ := fichiers.ReadFile("ui.html")
		w.Header().Set("Content-Type", "text/html; charset=utf-8")
		w.Write(b)
	})
	for _, f := range []string{"police.woff2", "fond.webp", "logo.webp"} {
		mux.HandleFunc("GET /"+jeton+"/"+f, func(w http.ResponseWriter, r *http.Request) { http.ServeFileFS(w, r, fichiers, f) })
	}
	mux.HandleFunc("GET /"+jeton+"/config", func(w http.ResponseWriter, r *http.Request) { envoyer(w, c) })
	mux.HandleFunc("GET /"+jeton+"/etat", func(w http.ResponseWriter, r *http.Request) {
		if cfgErr != nil {
			envoyer(w, etat{})
			return
		}
		envoyer(w, interroger(c.Adresse))
	})
	mux.HandleFunc("GET /"+jeton+"/travail", func(w http.ResponseWriter, r *http.Request) {
		t.Lock()
		defer t.Unlock()
		envoyer(w, t)
	})
	mux.HandleFunc("POST /"+jeton+"/jouer", func(w http.ResponseWriter, r *http.Request) {
		t.Lock()
		libre := t.Phase != "installation" && cfgErr == nil
		if libre {
			t.Phase = "installation"
		}
		t.Unlock()
		if libre {
			go t.jouer(c)
		}
	})
	// La page garde cette connexion ouverte : quand elle se ferme, le programme aussi.
	mux.HandleFunc("GET /"+jeton+"/vivant", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "text/event-stream")
		w.(http.Flusher).Flush()
		partis <- false
		<-r.Context().Done()
		partis <- true
	})
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Host != hote { // bloque une page web qui viserait ce port
			http.Error(w, "refusé", http.StatusForbidden)
			return
		}
		mux.ServeHTTP(w, r)
	})
}

func ouvrirPage(u string) error {
	app := []string{"--app=" + u, "--window-size=940,640"}
	switch runtime.GOOS {
	case "windows":
		for _, v := range []string{"ProgramFiles(x86)", "ProgramFiles"} {
			edge := filepath.Join(os.Getenv(v), `Microsoft\Edge\Application\msedge.exe`)
			if _, err := os.Stat(edge); err == nil {
				return exec.Command(edge, app...).Start()
			}
		}
		return exec.Command("rundll32", "url.dll,FileProtocolHandler", u).Start()
	case "darwin":
		if _, err := os.Stat("/Applications/Google Chrome.app"); err == nil {
			return exec.Command("open", append([]string{"-na", "Google Chrome", "--args"}, app...)...).Run()
		}
		return exec.Command("open", u).Run()
	}
	return exec.Command("xdg-open", u).Start()
}

// mettreAJour garde la config collée au .exe ; sur Mac elle est dans un fichier à part.
func mettreAJour() (relance string) {
	exe, err := os.Executable()
	if err != nil {
		return ""
	}
	nom, fin := "launcher-mac", []byte(nil)
	if runtime.GOOS == "windows" {
		nom = "launcher.exe"
		b, err := os.ReadFile(exe)
		n := len(b)
		if err != nil || n < 12 || string(b[n-8:]) != marque {
			return ""
		}
		t := int(binary.LittleEndian.Uint32(b[n-12:]))
		if t > n-12 {
			return ""
		}
		fin = b[n-12-t:]
	}
	// Hors ligne ou dossier protégé : on joue avec la version actuelle.
	if fait, _ := pack.MettreAJour(exe, nom, fin); fait {
		return exe
	}
	return ""
}

func main() {
	if exe := mettreAJour(); exe != "" {
		pack.Relancer(exe)
		return
	}
	c, cfgErr := lireConfig()
	l, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		panic(err)
	}
	jeton := rand.Text()
	partis := make(chan bool)
	go http.Serve(l, routes(jeton, l.Addr().String(), c, cfgErr, partis))
	u := fmt.Sprintf("http://%s/%s/", l.Addr(), jeton)
	if os.Getenv("SURVIE_TEST") != "" {
		fmt.Println(u)
	} else if err := ouvrirPage(u); err != nil {
		panic(err)
	}
	ouvertes := 0
	fin := time.NewTimer(2 * time.Minute) // personne n'a ouvert la page
	for {
		select {
		case parti := <-partis:
			if !parti {
				ouvertes++
				fin.Stop()
			} else if ouvertes--; ouvertes == 0 {
				fin.Reset(5 * time.Second) // laisse le temps d'un rechargement
			}
		case <-fin.C:
			return
		}
	}
}
