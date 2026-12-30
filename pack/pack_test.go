package pack

import (
	"crypto/sha512"
	"encoding/hex"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"testing"
)

func TestInstallerMods(t *testing.T) {
	corps := []byte("jar")
	h := sha512.Sum512(corps)
	mauvais := false
	mux := http.NewServeMux()
	s := httptest.NewServer(mux)
	defer s.Close()
	mux.HandleFunc("/v2/versions", func(w http.ResponseWriter, r *http.Request) {
		var ids []string
		json.Unmarshal([]byte(r.URL.Query().Get("ids")), &ids)
		out := []any{}
		for _, id := range ids {
			out = append(out, map[string]any{"id": id, "files": []any{map[string]any{"url": s.URL + "/f", "filename": id + ".jar", "primary": true, "hashes": map[string]string{"sha512": hex.EncodeToString(h[:])}}}})
		}
		json.NewEncoder(w).Encode(out)
	})
	mux.HandleFunc("/f", func(w http.ResponseWriter, r *http.Request) {
		if mauvais {
			w.Write([]byte("pirate"))
			return
		}
		w.Write(corps)
	})
	Modrinth = s.URL
	d := t.TempDir()
	rien := func(int, int, string) {}
	os.WriteFile(filepath.Join(d, "perso.jar"), corps, 0o644)
	os.WriteFile(filepath.Join(d, "vieux.jar"), corps, 0o644)
	os.WriteFile(filepath.Join(d, suivi), []byte(`["vieux.jar"]`), 0o644)
	if err := InstallerMods(d, "serveur", rien); err != nil {
		t.Fatal(err)
	}
	if _, err := os.Stat(filepath.Join(d, "perso.jar")); err != nil {
		t.Fatal("un mod ajouté à la main a été supprimé")
	}
	if _, err := os.Stat(filepath.Join(d, "vieux.jar")); err == nil {
		t.Fatal("ancien mod du pack encore là")
	}
	j, _ := filepath.Glob(filepath.Join(d, "*.jar"))
	if len(j) != len(Mods("serveur"))+1 {
		t.Fatal(len(j))
	}
	mauvais = true
	if InstallerMods(t.TempDir(), "client", rien) == nil {
		t.Fatal("empreinte fausse acceptée")
	}
}

func TestAdresse(t *testing.T) {
	for a, ok := range map[string]bool{"abc.joinmc.link": true, "1.2.3.4:25565": true, "": false, "-x": false, "a b": false, "http://x": false} {
		if AdresseValide(a) != ok {
			t.Error(a)
		}
	}
}
