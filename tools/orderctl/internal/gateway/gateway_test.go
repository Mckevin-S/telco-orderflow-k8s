package gateway

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestMigrationLitLAvancement(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path != "/migration/routes" {
			t.Errorf("chemin inattendu %s", r.URL.Path)
		}
		w.Write([]byte(`{"routes":[{"feature":"prise-de-commande","path":"/api/orders/**","target":"NEW"}],"migrated":1,"total":3,"progressPercent":33}`))
	}))
	defer srv.Close()

	s, err := Client{BaseURL: srv.URL}.Migration(context.Background())
	if err != nil {
		t.Fatal(err)
	}
	if s.ProgressPercent != 33 || s.Routes[0].Target != "NEW" {
		t.Fatalf("état inattendu %+v", s)
	}
}

func TestOrderIntrouvable(t *testing.T) {
	srv := httptest.NewServer(http.NotFoundHandler())
	defer srv.Close()

	_, err := Client{BaseURL: srv.URL}.Order(context.Background(), "X")
	if !errors.Is(err, ErrNotFound) {
		t.Fatalf("ErrNotFound attendu, obtenu %v", err)
	}
}
