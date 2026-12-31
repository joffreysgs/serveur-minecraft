package main

import (
	"crypto/sha512"
	"encoding/hex"
	"encoding/json"
	"io"
	"net"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"

	"survie/pack"
)

func TestInstaller(t *testing.T) {
	h := sha512.Sum512([]byte("jar"))
	mux := http.NewServeMux()
	s := httptest.NewServer(mux)
	defer s.Close()
	mux.HandleFunc("/f", func(w http.ResponseWriter, r *http.Request) { io.WriteString(w, "jar") })
	mux.HandleFunc("/v2/versions/loader/", func(w http.ResponseWriter, r *http.Request) {
		io.WriteString(w, `{"id":"fabric","inheritsFrom":"26.4.1","mainClass":"X","arguments":{"game":[],"jvm":["a"]},"libraries":[]}`)
	})
	mux.HandleFunc("/v2/versions", func(w http.ResponseWriter, r *http.Request) {
		var ids []string
		json.Unmarshal([]byte(r.URL.Query().Get("ids")), &ids)
		out := []any{}
		for _, id := range ids {
			out = append(out, map[string]any{"id": id, "files": []any{map[string]any{"url": s.URL + "/f", "filename": id + ".jar", "hashes": map[string]string{"sha512": hex.EncodeToString(h[:])}}}})
		}
		json.NewEncoder(w).Encode(out)
	})
	pack.Modrinth, pack.Fabric = s.URL, s.URL
	c := pack.Config{Nom: "Chez Nous", Adresse: "a.joinmc.link"}
	rien := func(int, int, string) {}
	mc := t.TempDir()
	if installer(mc, c, rien) == nil {
		t.Fatal("aurait dû réclamer Minecraft")
	}
	lp := filepath.Join(mc, "launcher_profiles.json")
	os.WriteFile(lp, []byte(`{"profiles":{"autre":{"name":"Mien"}},"settings":{"n":12345678901234567890},"version":6}`), 0o644)
	if err := installer(mc, c, rien); err != nil {
		t.Fatal(err)
	}
	// La mémoire et la fenêtre réglées par la personne doivent survivre à une mise à jour.
	b, _ := os.ReadFile(lp)
	os.WriteFile(lp, []byte(strings.NewReplacer("-Xmx4G", "-Xmx8G", "1280", "1600").Replace(string(b))), 0o644)
	if err := installer(mc, c, rien); err != nil {
		t.Fatal(err)
	}
	b, _ = os.ReadFile(lp)
	for _, v := range []string{`"Mien"`, "12345678901234567890", `"survie-chez-nous-26.4.1"`, "-Xmx8G", "1600"} {
		if !strings.Contains(string(b), v) {
			t.Errorf("%s absent de %s", v, b)
		}
	}
	b, _ = os.ReadFile(filepath.Join(mc, "versions", "survie-chez-nous-26.4.1", "survie-chez-nous-26.4.1.json"))
	if !strings.Contains(string(b), "--quickPlayMultiplayer") || !strings.Contains(string(b), "a.joinmc.link") {
		t.Error(string(b))
	}
	b, _ = os.ReadFile(filepath.Join(mc, "survie-chez-nous", "servers.dat"))
	want := "\x0a\x00\x00\x09\x00\x07servers\x0a\x00\x00\x00\x01\x08\x00\x04name\x00\x09Chez Nous\x08\x00\x02ip\x00\x0da.joinmc.link\x00\x00"
	if string(b) != want {
		t.Errorf("%q", b)
	}
}

func TestInterroger(t *testing.T) {
	l, _ := net.Listen("tcp", "127.0.0.1:0")
	go func() {
		c, _ := l.Accept()
		buf := make([]byte, 64)
		c.Read(buf)
		j := `{"players":{"online":2,"max":10,"sample":[{"name":"Alex"},{"name":"Zoe"}]}}`
		c.Write(append([]byte{byte(len(j) + 2), 0, byte(len(j))}, j...))
	}()
	if e := interroger(l.Addr().String()); !e.EnLigne || e.Joueurs != 2 || len(e.Noms) != 2 {
		t.Fatal(e)
	}
	l.Close()
	if interroger(l.Addr().String()).EnLigne {
		t.Fatal("éteint vu en ligne")
	}
}

func TestHoteRefuse(t *testing.T) {
	r := httptest.NewRecorder()
	q := httptest.NewRequest("POST", "/j/jouer", nil)
	q.Host = "pirate.example"
	routes("j", "127.0.0.1:1", pack.Config{}, nil, nil).ServeHTTP(r, q)
	if r.Code != 403 {
		t.Fatal(r.Code)
	}
}
