//go:build !windows

package main

import (
	"archive/zip"
	"bufio"
	"encoding/json"
	"os"
	"os/exec"
	"path/filepath"
	"strings"
	"syscall"
	"testing"
	"time"

	"survie/pack"
)

func TestSauvegarde(t *testing.T) {
	t.Chdir(t.TempDir())
	if err := sauvegarder(); err != nil {
		t.Fatal(err)
	}
	os.MkdirAll("world/region", 0o755)
	os.WriteFile("world/region/r.mca", []byte("monde"), 0o644)
	os.WriteFile("world/session.lock", nil, 0o644)
	os.Mkdir("sauvegardes", 0o755)
	for _, j := range "123456" {
		os.WriteFile("sauvegardes/2020-01-0"+string(j)+".zip", nil, 0o644)
	}
	if err := sauvegarder(); err != nil {
		t.Fatal(err)
	}
	l, _ := filepath.Glob("sauvegardes/*")
	if len(l) != garder {
		t.Fatal(l)
	}
	z, err := zip.OpenReader(l[len(l)-1])
	if err != nil || len(z.File) != 1 || z.File[0].Name != "world/region/r.mca" {
		t.Fatal(err, z)
	}
}

// Un faux Java joue le rôle du serveur et note ce qu'il reçoit.
func TestTourner(t *testing.T) {
	d := t.TempDir()
	t.Chdir(d)
	os.MkdirAll("world", 0o755)
	os.WriteFile("world/level.dat", []byte("x"), 0o644)
	os.WriteFile("java.sh", []byte(`#!/bin/sh
echo "[12:00:00] [Server thread/INFO]: Done (1s)! For help"
while read l; do echo "$l" >> recu; case "$l" in
"save-all flush") echo "[x]: Saved the game";; save-on) exit 0;; esac; done
`), 0o755)
	r, w, _ := os.Pipe()
	go func() {
		for {
			if _, err := os.Stat("recu"); err == nil { // le faux serveur tourne
				break
			}
			time.Sleep(10 * time.Millisecond)
		}
		syscall.Kill(os.Getpid(), syscall.SIGINT)
		time.Sleep(200 * time.Millisecond)
		w.WriteString("adresse pas valide\nadresse a.joinmc.link\nmodo Zoe\nsauvegarde\n")
	}()
	c := config{Config: pack.Config{Nom: "N"}, Pseudo: "Steve", RamGo: 2}
	if err := tourner(bufio.NewReader(r), c, filepath.Join(d, "java.sh"), "x.jar"); err != nil {
		t.Fatal(err)
	}
	b, _ := os.ReadFile("recu")
	for _, x := range []string{"lp user Zoe parent add modo", "lp group modo permission set ff.modo true", "save-off\nsave-all flush\nsave-on"} {
		if !strings.Contains(string(b), x) {
			t.Errorf("%q absent de %s", x, b)
		}
	}
	if b, _ := os.ReadFile(fichierConfig); !strings.Contains(string(b), "a.joinmc.link") {
		t.Error(string(b))
	}
	if l, _ := filepath.Glob("sauvegardes/*.zip"); len(l) != 1 {
		t.Error(l)
	}
	// Les launchers produits se relisent bien.
	os.Chmod("Pour tes amis/Launcher Windows.exe", 0o755)
	if out, err := exec.Command("unzip", "-l", "Pour tes amis/Launcher Mac.zip").CombinedOutput(); err != nil || !strings.Contains(string(out), "Resources/serveur.json") {
		t.Fatal(err, string(out))
	}
}

func TestMonLauncher(t *testing.T) {
	t.Chdir(t.TempDir())
	if err := launcherWindows(monLauncher, pack.Config{Nom: "N", Adresse: "localhost"}); err != nil {
		t.Fatal(err)
	}
	b, _ := os.ReadFile(monLauncher)
	if want := `{"nom":"N","adresse":"localhost"}` + "\x21\x00\x00\x00SURVIECF"; !strings.HasSuffix(string(b), want) {
		t.Fatalf("%q", b[len(b)-60:])
	}
}

// Chaque fenêtre doit rester du JSON valide une fois le pseudo inséré, et chaque bouton viser une commande qui existe.
func TestMenu(t *testing.T) {
	t.Chdir(t.TempDir())
	if err := installerMenu(); err != nil {
		t.Fatal(err)
	}
	type noeud struct {
		ID, Type            string
		Literals, Arguments []noeud
		Executes            []any
	}
	var cmds []noeud
	b, _ := os.ReadFile("config/melius-commands/commands/ff.json")
	if err := json.Unmarshal(b, &cmds); err != nil {
		t.Fatal(err)
	}
	var existe func(n noeud, mots []string) bool
	existe = func(n noeud, mots []string) bool {
		if len(mots) == 0 {
			return len(n.Executes) > 0
		}
		for _, l := range n.Literals {
			if l.ID == mots[0] {
				return existe(l, mots[1:])
			}
		}
		for _, a := range n.Arguments {
			if a.Type == "brigadier:string greedy" {
				return true
			}
			return existe(a, mots[1:])
		}
		return false
	}
	boutons := 0
	for _, f := range []string{"afficher", "sanctions_afficher"} {
		b, err := os.ReadFile("world/datapacks/ff/data/ff/function/" + f + ".mcfunction")
		if err != nil {
			t.Fatal(err)
		}
		l := strings.NewReplacer("$(p)", "Zoe_1", "$(s)", "$", "$(gel)", "Geler", "$(spec)", "S").Replace(string(b))
		var d struct {
			Actions []struct {
				Action struct{ Command, Template string }
			}
		}
		if err := json.Unmarshal([]byte(strings.TrimPrefix(l, "$dialog show @s ")), &d); err != nil {
			t.Fatal(f, err)
		}
		for _, a := range d.Actions {
			c := a.Action.Command + a.Action.Template
			for _, duree := range []string{"1h", "definitif"} {
				mots := strings.Fields(strings.NewReplacer("$(raison)", "Vol", "$(duree)", duree).Replace(c))
				if mots[0] != "ffm" || !existe(cmds[1], mots[1:]) || !existe(cmds[2], mots[1:]) {
					t.Error("bouton sans commande :", c)
				}
			}
			boutons++
		}
	}
	if boutons != 14 {
		t.Error(boutons)
	}
}
