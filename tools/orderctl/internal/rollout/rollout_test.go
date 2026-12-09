package rollout

import (
	"bytes"
	"strings"
	"testing"
)

func TestAbortAppelleKubectlArgoRollouts(t *testing.T) {
	var got []string
	run := func(name string, args ...string) error { got = append([]string{name}, args...); return nil }

	if err := Abort(run, "order-service", "orderflow", false, &bytes.Buffer{}); err != nil {
		t.Fatal(err)
	}
	want := "kubectl argo rollouts abort order-service --namespace orderflow"
	if strings.Join(got, " ") != want {
		t.Fatalf("commande %q, attendu %q", strings.Join(got, " "), want)
	}
}

func TestLaSimulationNExecuteRien(t *testing.T) {
	called := false
	run := func(string, ...string) error { called = true; return nil }
	var out bytes.Buffer

	if err := Promote(run, "order-service", "orderflow", true, &out); err != nil {
		t.Fatal(err)
	}
	if called || !strings.Contains(out.String(), "[simulation]") {
		t.Fatalf("simulation attendue, sortie %q, exécuté=%v", out.String(), called)
	}
}
