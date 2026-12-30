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
