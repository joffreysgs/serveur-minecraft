package pack

import (
	"crypto/sha256"
	"fmt"
	"io"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"testing"
)

func TestMettreAJour(t *testing.T) {
	tag, digest := "v3", fmt.Sprintf("sha256:%x", sha256.Sum256([]byte("neuf")))
	mux := http.NewServeMux()
	s := httptest.NewServer(mux)
	defer s.Close()
	mux.HandleFunc("/f", func(w http.ResponseWriter, r *http.Request) { io.WriteString(w, "neuf") })
	mux.HandleFunc("/repos/"+Depot+"/releases/latest", func(w http.ResponseWriter, r *http.Request) {
		fmt.Fprintf(w, `{"tag_name":%q,"assets":[{"name":"x.exe","digest":%q,"browser_download_url":"%s/f"}]}`, tag, digest, s.URL)
	})
	mux.HandleFunc("/repos/"+Depot+"/releases", func(w http.ResponseWriter, r *http.Request) {
		fmt.Fprintf(w, `[{"tag_name":"v9","assets":[]},{"tag_name":"beta-2","assets":[]},{"tag_name":"beta-10","assets":[{"name":"x.exe","digest":%q,"browser_download_url":"%s/f"}]}]`, digest, s.URL)
	})
	GitHub = s.URL
	defer func() { Version, Canal = "0", "" }()
	exe := filepath.Join(t.TempDir(), "x.exe")
	essai := func(version, contenu string, fait, echec bool) {
		t.Helper()
		os.WriteFile(exe, []byte("vieux"), 0o755)
		Version = version
		ok, err := MettreAJour(exe, "x.exe", []byte("+fin"))
		b, _ := os.ReadFile(exe)
		if ok != fait || (err != nil) != echec || string(b) != contenu {
			t.Errorf("version %s : %v %v %q", version, ok, err, b)
		}
	}
	essai("0", "vieux", false, false)
	essai("3", "vieux", false, false)
	essai("4", "vieux", false, false)
	essai("2", "neuf+fin", true, false)
	Canal = "beta"
	essai("2", "neuf+fin", true, false)
	essai("10", "vieux", false, false)
	Canal = ""
	digest = fmt.Sprintf("sha256:%064d", 0)
	essai("2", "vieux", false, true)
	digest = ""
	essai("2", "vieux", false, true)
	digest = fmt.Sprintf("sha256:%x", sha256.Sum256([]byte("neuf")))
	t.Setenv(dejaFait, "1")
	essai("2", "vieux", false, false)
}
