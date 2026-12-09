// orderctl : outil d'exploitation d'OrderFlow (état de la migration, analyse canary, rollback).
package main

import (
	"context"
	"errors"
	"flag"
	"fmt"
	"io"
	"os"
	"strings"
	"time"

	"github.com/Mckevin-S/telco-orderflow-k8s/tools/orderctl/internal/canary"
	"github.com/Mckevin-S/telco-orderflow-k8s/tools/orderctl/internal/gateway"
	"github.com/Mckevin-S/telco-orderflow-k8s/tools/orderctl/internal/rollout"
)

const usage = `orderctl – exploitation d'OrderFlow

Commandes :
  migration     avancement de la migration strangler fig
  order ID      état d'une commande et participant attendu
  canary-check  analyse Prometheus du canary (code 2 si la promotion est refusée)
  promote       promouvoir le rollout canary
  rollback      interrompre le canary et revenir à la version stable

Variables : ORDERFLOW_GATEWAY (défaut http://localhost:8080), PROMETHEUS_URL (défaut http://localhost:9090)
`

func main() {
	os.Exit(run(os.Args[1:], os.Stdout, os.Stderr))
}

func env(key, def string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	return def
}

func run(args []string, out, errOut io.Writer) int {
	if len(args) == 0 {
		fmt.Fprint(errOut, usage)
		return 1
	}
	ctx, cancel := context.WithTimeout(context.Background(), 30*time.Second)
	defer cancel()
	gw := gateway.Client{BaseURL: env("ORDERFLOW_GATEWAY", "http://localhost:8080")}

	switch args[0] {
	case "migration":
		s, err := gw.Migration(ctx)
		if err != nil {
			fmt.Fprintln(errOut, err)
			return 1
		}
		fmt.Fprintf(out, "Migration : %d/%d fonctionnalités (%d %%)\n", s.Migrated, s.Total, s.ProgressPercent)
		for _, r := range s.Routes {
			fmt.Fprintf(out, "  %-22s %-26s %s\n", r.Feature, r.Path, r.Target)
		}
		return 0

	case "order":
		if len(args) < 2 {
			fmt.Fprintln(errOut, "usage : orderctl order ID")
			return 1
		}
		o, err := gw.Order(ctx, args[1])
		if errors.Is(err, gateway.ErrNotFound) {
			fmt.Fprintf(errOut, "commande %s introuvable\n", args[1])
			return 1
		} else if err != nil {
			fmt.Fprintln(errOut, err)
			return 1
		}
		fmt.Fprintf(out, "Commande %s : %s\nHistorique : %s\n", o.ID, o.Status, strings.Join(o.History, " → "))
		if step, waiting := gateway.StuckStatuses[o.Status]; waiting {
			fmt.Fprintf(out, "En attente du participant : %s (voir les runbooks si l'attente dépasse 15 min)\n", step)
		}
		return 0

	case "canary-check":
		fs := flag.NewFlagSet("canary-check", flag.ContinueOnError)
		fs.SetOutput(errOut)
		app := fs.String("app", "order-service", "application analysée")
		window := fs.String("window", "5m", "fenêtre d'analyse PromQL")
		maxErr := fs.Float64("max-error-rate", 0.01, "taux d'erreur 5xx maximal")
		maxP95 := fs.Duration("max-p95", 300*time.Millisecond, "latence p95 maximale")
		minReq := fs.Float64("min-requests", 100, "trafic minimal")
		if err := fs.Parse(args[1:]); err != nil {
			return 1
		}
		m, err := canary.Prometheus{BaseURL: env("PROMETHEUS_URL", "http://localhost:9090")}.Collect(ctx, *app, "canary", *window)
		if err != nil {
			fmt.Fprintln(errOut, err)
			return 1
		}
		v := canary.Evaluate(m, canary.Thresholds{MaxErrorRate: *maxErr, MaxP95Latency: *maxP95, MinRequests: *minReq})
		fmt.Fprintf(out, "Canary %s : %.0f requêtes, %.2f %% d'erreurs, p95 %s\n", *app, m.Requests, m.ErrorRate*100, m.P95Latency)
		if !v.Promote {
			fmt.Fprintf(out, "Promotion refusée : %s\n", strings.Join(v.Reasons, " ; "))
			return 2
		}
		fmt.Fprintln(out, "Promotion autorisée")
		return 0

	case "promote", "rollback":
		fs := flag.NewFlagSet(args[0], flag.ContinueOnError)
		fs.SetOutput(errOut)
		name := fs.String("rollout", "order-service", "nom du Rollout")
		ns := fs.String("namespace", "orderflow", "namespace Kubernetes")
		dry := fs.Bool("dry-run", false, "afficher la commande sans l'exécuter")
		if err := fs.Parse(args[1:]); err != nil {
			return 1
		}
		action := rollout.Promote
		if args[0] == "rollback" {
			action = rollout.Abort
		}
		if err := action(rollout.ExecRunner(out), *name, *ns, *dry, out); err != nil {
			fmt.Fprintln(errOut, err)
			return 1
		}
		return 0
	}

	fmt.Fprint(errOut, usage)
	return 1
}
