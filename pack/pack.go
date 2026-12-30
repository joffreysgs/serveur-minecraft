// Package pack télécharge les mods figés dans pack.json, côté serveur ou client.
package pack

import (
	"crypto/sha256"
	"crypto/sha512"
	_ "embed"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"hash"
	"io"
	"io/fs"
	"net/http"
	"net/url"
	"os"
	"path/filepath"
	"regexp"
	"strings"
	"time"
)

const (
	MC        = "26.4.1"
	Loader    = "0.20.1"
	Installer = "2.0.1"
	suivi     = ".pack.json"
)

var (
	Modrinth = "https://api.modrinth.com"
	Fabric   = "https://meta.fabricmc.net"

	adresseOK = regexp.MustCompile(`^[a-zA-Z0-9]([a-zA-Z0-9.-]*[a-zA-Z0-9])?(:[0-9]{1,5})?$`)
	client    = &http.Client{Transport: &http.Transport{
		Proxy: http.ProxyFromEnvironment, ResponseHeaderTimeout: 30 * time.Second, TLSHandshakeTimeout: 15 * time.Second,
	}, Timeout: 20 * time.Minute}
)

//go:embed pack.json
var packJSON []byte

// Le mod maison voyage dans les programmes : serveur et joueurs ont ainsi toujours la même version.
//
//go:embed cabane.jar
var cabane []byte

const jarCabane = "cabane.jar"

type Mod struct{ Nom, Version, Cote string }

// Config est ce que le serveur glisse dans le launcher des joueurs.
type Config struct {
	Nom     string `json:"nom"`
	Adresse string `json:"adresse"`
}

func AdresseValide(a string) bool { return adresseOK.MatchString(a) }

func Mods(cote string) []Mod {
	var tous, r []Mod
	if err := json.Unmarshal(packJSON, &tous); err != nil {
		panic(err)
	}
	for _, m := range tous {
		if m.Cote == cote || m.Cote == "tous" {
			r = append(r, m)
		}
	}
	return r
}

func get(u string) (*http.Response, error) {
	req, err := http.NewRequest("GET", u, nil)
	if err != nil {
		return nil, err
	}
	req.Header.Set("User-Agent", "survie-entre-amis/1.0")
	res, err := client.Do(req)
	if err != nil {
		return nil, err
	}
	if res.StatusCode != 200 {
		res.Body.Close()
		return nil, fmt.Errorf("%s a répondu %s", req.URL.Host, res.Status)
	}
	return res, nil
}

func Lire(u string) ([]byte, error) {
	res, err := get(u)
	if err != nil {
		return nil, err
	}
	defer res.Body.Close()
	return io.ReadAll(res.Body)
}

func empreinte(chemin, attendu string) bool {
	f, err := os.Open(chemin)
	if err != nil {
		return false
	}
	defer f.Close()
	h := hacheur(attendu)
	_, err = io.Copy(h, f)
	return err == nil && strings.EqualFold(hex.EncodeToString(h.Sum(nil)), attendu)
}

func hacheur(attendu string) hash.Hash {
	if len(attendu) == 64 {
		return sha256.New()
	}
	return sha512.New()
}

// Telecharger n'installe le fichier que complet, et conforme à l'empreinte si elle est donnée.
func Telecharger(u, dest, attendu string) error {
	if attendu != "" && empreinte(dest, attendu) {
		return nil
	}
	var err error
	for essai := range 3 {
		time.Sleep(time.Duration(essai) * time.Second)
		if err = telecharger(u, dest, attendu); err == nil {
			return nil
		}
	}
	return fmt.Errorf("téléchargement de %s : %w", filepath.Base(dest), err)
}

func telecharger(u, dest, attendu string) error {
	res, err := get(u)
	if err != nil {
		return err
	}
	defer res.Body.Close()
	tmp := dest + ".part"
	f, err := os.Create(tmp)
	if err != nil {
		return err
	}
	_, err = io.Copy(f, res.Body)
	if err = errors.Join(err, f.Close()); err != nil {
		return err
	}
	if attendu != "" && !empreinte(tmp, attendu) {
		return errors.New("fichier corrompu")
	}
	return os.Rename(tmp, dest)
}

// InstallerMods met dir à jour, sans toucher aux mods que la personne y a ajoutés elle-même.
func InstallerMods(dir, cote string, avance func(fait, total int, nom string)) error {
	mods := Mods(cote)
	ids := make([]string, len(mods))
	noms := map[string]string{}
	for i, m := range mods {
		ids[i], noms[m.Version] = m.Version, m.Nom
	}
	q, _ := json.Marshal(ids)
	brut, err := Lire(Modrinth + "/v2/versions?ids=" + url.QueryEscape(string(q)))
	if err != nil {
		return fmt.Errorf("liste des mods : %w", err)
	}
	var versions []struct {
		ID    string
		Files []struct {
			URL, Filename string
			Primary       bool
			Hashes        struct{ Sha512 string }
		}
	}
	if err := json.Unmarshal(brut, &versions); err != nil {
		return err
	}
	if len(versions) != len(mods) {
		return fmt.Errorf("Modrinth ne propose plus que %d mods sur %d", len(versions), len(mods))
	}
	if err := os.MkdirAll(dir, 0o755); err != nil {
		return err
	}
	voulus := map[string]bool{}
	for i, v := range versions {
		if len(v.Files) == 0 {
			return fmt.Errorf("%s n'a pas de fichier", noms[v.ID])
		}
		f := v.Files[0]
		for _, x := range v.Files {
			if x.Primary {
				f = x
			}
		}
		if f.Filename != filepath.Base(f.Filename) || !strings.HasSuffix(f.Filename, ".jar") || len(f.Hashes.Sha512) != 128 {
			return fmt.Errorf("%s : fichier inattendu", noms[v.ID])
		}
		avance(i, len(versions), noms[v.ID])
		if err := Telecharger(f.URL, filepath.Join(dir, f.Filename), f.Hashes.Sha512); err != nil {
			return err
		}
		voulus[f.Filename] = true
	}
	if err := os.WriteFile(filepath.Join(dir, jarCabane), cabane, 0o644); err != nil {
		return err
	}
	voulus[jarCabane] = true
	var anciens []string
	if b, err := os.ReadFile(filepath.Join(dir, suivi)); err == nil {
		_ = json.Unmarshal(b, &anciens)
	}
	liste := []string{}
	for n := range voulus {
		liste = append(liste, n)
	}
	for _, n := range anciens {
		if !voulus[n] && n == filepath.Base(n) {
			if err := os.Remove(filepath.Join(dir, n)); err != nil && !errors.Is(err, fs.ErrNotExist) {
				return err
			}
		}
	}
	b, _ := json.Marshal(liste)
	avance(len(versions), len(versions), "")
	return os.WriteFile(filepath.Join(dir, suivi), b, 0o644)
}
