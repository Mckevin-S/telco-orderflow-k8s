package main

import (
	"bytes"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestOrderSignaleLeParticipantAttendu(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Write([]byte(`{"id":"O-1","status":"PENDING_BILLING","history":["PENDING_ELIGIBILITY","PENDING_PROVISIONING","PENDING_BILLING"]}`))
	}))
	defer srv.Close()
	t.Setenv("ORDERFLOW_GATEWAY", srv.URL)
	var out, errOut bytes.Buffer

	code := run([]string{"order", "O-1"}, &out, &errOut)

	if code != 0 || !strings.Contains(out.String(), "En attente du participant : facturation") {
		t.Fatalf("code %d, sortie %q, erreurs %q", code, out.String(), errOut.String())
	}
}

func TestCanaryCheckRefuseAvecLeCode2(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		value := "1000"
		if strings.Contains(r.URL.Query().Get("query"), `5..`) {
			value = "100" // 10 % d'erreurs
		}
		if strings.Contains(r.URL.Query().Get("query"), "histogram_quantile") {
			value = "0.1"
		}
		w.Write([]byte(`{"status":"success","data":{"result":[{"value":[0,"` + value + `"]}]}}`))
	}))
	defer srv.Close()
	t.Setenv("PROMETHEUS_URL", srv.URL)
	var out bytes.Buffer

	code := run([]string{"canary-check", "--max-error-rate", "0.01"}, &out, &bytes.Buffer{})

	if code != 2 || !strings.Contains(out.String(), "Promotion refusée") {
		t.Fatalf("code %d, sortie %q", code, out.String())
	}
}

func TestRollbackEnSimulation(t *testing.T) {
	var out bytes.Buffer

	code := run([]string{"rollback", "--dry-run"}, &out, &bytes.Buffer{})

	if code != 0 || !strings.Contains(out.String(), "abort order-service") {
		t.Fatalf("code %d, sortie %q", code, out.String())
	}
}

func TestSansCommandeAfficheLAide(t *testing.T) {
	var errOut bytes.Buffer
	if run(nil, &bytes.Buffer{}, &errOut) != 1 || !strings.Contains(errOut.String(), "orderctl") {
		t.Fatal("l'aide était attendue")
	}
}
