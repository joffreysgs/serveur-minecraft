package pack

import (
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"os"
	"os/exec"
	"os/signal"
	"strconv"
	"strings"
	"time"
)

const (
	Depot    = "joffreysgs/serveur-minecraft"
	dejaFait = "SURVIE_MAJ" // empêche une relance en boucle si une version est mal numérotée
)

var (
	Version = "0" // numéro posé à la compilation ; 0 = version locale, jamais mise à jour
	Canal   = ""  // « beta » pour les préversions : elles ne suivent que les préversions, et ne touchent à rien d'autre
	GitHub  = "https://api.github.com"
)

func numero(tag string) (int, bool) {
	s, ok := strings.CutPrefix(tag, Canal+"-")
	n, err := strconv.Atoi(s)
	return n, ok && err == nil
}

type publication struct {
	Tag    string `json:"tag_name"`
	Assets []struct {
		Name, Digest string
		URL          string `json:"browser_download_url"`
	}
}

// NomServeur est le nom du programme du serveur dans les publications de ce canal.
func NomServeur() string {
	if Canal != "" {
		return "Serveur-" + Canal + ".exe"
	}
	return "Serveur.exe"
}

// MettreAJour remplace le programme exe par le fichier « nom » de la dernière version publiée.
// fin est recopié au bout du nouveau fichier : c'est là que le launcher Windows garde sa config.
func MettreAJour(exe, nom string, fin []byte) (bool, error) {
	ancien := exe + ".old"
	os.Remove(ancien) // reste de la mise à jour précédente
	actuelle, _ := strconv.Atoi(Version)
	if actuelle == 0 || os.Getenv(dejaFait) != "" {
		return false, nil
	}
	ou := "/releases/latest"
	if Canal != "" {
		ou = "/releases?per_page=30"
	}
	res, err := (&http.Client{Timeout: 8 * time.Second}).Get(GitHub + "/repos/" + Depot + ou)
	if err != nil {
		return false, err
	}
	defer res.Body.Close()
	if res.StatusCode != 200 {
		return false, errors.New("GitHub a répondu " + res.Status)
	}
	var r publication
	if Canal == "" {
		err = json.NewDecoder(res.Body).Decode(&r)
	} else {
		var l []publication // GitHub ne les range pas par date : on garde le plus grand numéro du canal
		err = json.NewDecoder(res.Body).Decode(&l)
		for _, p := range l {
			if n, ok := numero(p.Tag); ok {
				if haut, _ := numero(r.Tag); n > haut {
					r = p
				}
			}
		}
	}
	if err != nil {
		return false, err
	}
	derniere, err := strconv.Atoi(strings.TrimPrefix(strings.TrimPrefix(r.Tag, "v"), Canal+"-"))
	if err != nil || derniere <= actuelle {
		return false, err
	}
	for _, a := range r.Assets {
		if a.Name != nom {
			continue
		}
		somme, ok := strings.CutPrefix(a.Digest, "sha256:")
		if !ok || len(somme) != 64 {
			return false, errors.New("empreinte absente de la version publiée")
		}
		neuf := exe + ".new"
		if err := Telecharger(a.URL, neuf, somme); err != nil {
			return false, err
		}
		f, err := os.OpenFile(neuf, os.O_APPEND|os.O_WRONLY, 0)
		if err != nil {
			return false, err
		}
		_, err = f.Write(fin)
		if err = errors.Join(err, f.Close(), os.Chmod(neuf, 0o755)); err != nil {
			return false, err
		}
		// Windows refuse d'écraser un programme ouvert, mais accepte de le renommer.
		if err := os.Rename(exe, ancien); err != nil {
			return false, err
		}
		if err := os.Rename(neuf, exe); err != nil {
			return false, errors.Join(err, os.Rename(ancien, exe))
		}
		return true, nil
	}
	return false, fmt.Errorf("%s absent de la version %s", nom, r.Tag)
}

// Relancer démarre la nouvelle version dans la même fenêtre et attend sa fin.
func Relancer(exe string) error {
	signal.Ignore(os.Interrupt)
	c := exec.Command(exe)
	c.Stdin, c.Stdout, c.Stderr = os.Stdin, os.Stdout, os.Stderr
	c.Env = append(os.Environ(), dejaFait+"=1")
	return c.Run()
}
