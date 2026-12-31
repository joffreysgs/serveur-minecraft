//go:build !windows

package main

import (
	"archive/zip"
	"bufio"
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
	for _, x := range []string{"grade Zoe modo", "save-off\nsave-all flush\nsave-on"} {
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

func TestChoisirCarte(t *testing.T) {
	lire := func(f string) string { b, _ := os.ReadFile(f); return string(b) }
	for _, x := range []struct{ tape, beta, monde string }{{"1\n2\n", "", ""}, {"1\n", "beta", "beta"}, {"\n3\n", "beta", "vieux"}} {
		t.Chdir(t.TempDir())
		os.Mkdir("world", 0o755)
		os.WriteFile("world/level.dat", []byte("vieux"), 0o644)
		if x.beta != "" {
			os.MkdirAll("Hautebrume beta/world/region", 0o755)
			os.WriteFile("Hautebrume beta/world/level.dat", []byte(x.beta), 0o644)
			os.WriteFile("Hautebrume beta/world/region/r.mca", []byte("r"), 0o644)
		}
		var c config
		if err := choisirCarte(bufio.NewReader(strings.NewReader(x.tape)), &c); err != nil || !c.Carte {
			t.Fatal(x, err)
		}
		if lire("world/level.dat") != x.monde || lire("Hautebrume beta/world/level.dat") != x.beta || x.monde == "beta" && lire("world/region/r.mca") != "r" {
			t.Fatal(x, lire("world/level.dat"))
		}
		if l, _ := filepath.Glob("ancienne carte */level.dat"); x.monde != "vieux" && (len(l) != 1 || lire(l[0]) != "vieux") {
			t.Fatal("ancienne carte perdue", x)
		}
		// Une seule fois : la question ne revient pas.
		if err := choisirCarte(bufio.NewReader(strings.NewReader("")), &c); err != nil {
			t.Fatal(err)
		}
	}
	// Première installation : aucune carte, aucune question.
	t.Chdir(t.TempDir())
	if c := (config{}); choisirCarte(bufio.NewReader(strings.NewReader("")), &c) != nil || !c.Carte {
		t.Fatal("question posée sans carte")
	}
}
