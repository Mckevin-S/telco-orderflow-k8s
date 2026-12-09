package canary

import (
	"context"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"
)

var seuils = Thresholds{MaxErrorRate: 0.01, MaxP95Latency: 300 * time.Millisecond, MinRequests: 100}

func TestEvaluate(t *testing.T) {
	cas := []struct {
		nom      string
		mesures  Metrics
		promu    bool
		contient string
	}{
		{"canary sain", Metrics{Requests: 1000, ErrorRate: 0.002, P95Latency: 120 * time.Millisecond}, true, ""},
		{"trop d'erreurs", Metrics{Requests: 1000, ErrorRate: 0.05, P95Latency: 120 * time.Millisecond}, false, "taux d'erreur"},
		{"trop lent", Metrics{Requests: 1000, ErrorRate: 0, P95Latency: 900 * time.Millisecond}, false, "latence p95"},
		{"pas assez de trafic", Metrics{Requests: 10}, false, "trafic insuffisant"},
	}
	for _, c := range cas {
		t.Run(c.nom, func(t *testing.T) {
			v := Evaluate(c.mesures, seuils)
			if v.Promote != c.promu {
				t.Fatalf("promotion = %v, attendu %v (%v)", v.Promote, c.promu, v.Reasons)
			}
			if c.contient != "" && !strings.Contains(strings.Join(v.Reasons, ";"), c.contient) {
				t.Fatalf("motifs %v sans %q", v.Reasons, c.contient)
			}
		})
	}
}

func TestQueriesCibleLeCanaryDeLApplication(t *testing.T) {
	req, errs, p95 := Queries("order-service", "canary", "5m")
	for _, q := range []string{req, errs, p95} {
		if !strings.Contains(q, `application="order-service"`) || !strings.Contains(q, `track="canary"`) {
			t.Fatalf("requête mal ciblée : %s", q)
		}
	}
	if !strings.Contains(errs, `status=~"5.."`) {
		t.Fatalf("la requête d'erreurs doit filtrer les 5xx : %s", errs)
	}
}

func TestCollectCalculeLeTauxDErreur(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		q := r.URL.Query().Get("query")
		value := "1000"
		switch {
		case strings.Contains(q, "histogram_quantile"):
			value = "0.25"
		case strings.Contains(q, `status=~"5.."`):
			value = "20"
		}
		w.Write([]byte(`{"status":"success","data":{"resultType":"vector","result":[{"metric":{},"value":[1733731200,"` + value + `"]}]}}`))
	}))
	defer srv.Close()

	m, err := Prometheus{BaseURL: srv.URL}.Collect(context.Background(), "order-service", "canary", "5m")
	if err != nil {
		t.Fatal(err)
	}
	if m.Requests != 1000 || m.ErrorRate != 0.02 || m.P95Latency != 250*time.Millisecond {
		t.Fatalf("mesures inattendues : %+v", m)
	}
}

func TestCollectSansSerieVautZero(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Write([]byte(`{"status":"success","data":{"resultType":"vector","result":[]}}`))
	}))
	defer srv.Close()

	m, err := Prometheus{BaseURL: srv.URL}.Collect(context.Background(), "order-service", "canary", "5m")
	if err != nil || m.Requests != 0 || m.ErrorRate != 0 {
		t.Fatalf("attendu zéro sans erreur, obtenu %+v / %v", m, err)
	}
}

func TestCollectRemonteUneRequeteRefusee(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Write([]byte(`{"status":"error","error":"parse error"}`))
	}))
	defer srv.Close()

	if _, err := (Prometheus{BaseURL: srv.URL}).Collect(context.Background(), "a", "canary", "5m"); err == nil {
		t.Fatal("une erreur était attendue")
	}
}
