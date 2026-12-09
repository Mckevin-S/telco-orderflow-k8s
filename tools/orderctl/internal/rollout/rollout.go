// Package rollout pilote Argo Rollouts via le plugin kubectl.
package rollout

import (
	"fmt"
	"io"
	"os/exec"
)

// Runner exécute une commande ; remplaçable en test.
type Runner func(name string, args ...string) error

// ExecRunner exécute réellement la commande et relaie sa sortie.
func ExecRunner(out io.Writer) Runner {
	return func(name string, args ...string) error {
		cmd := exec.Command(name, args...)
		cmd.Stdout, cmd.Stderr = out, out
		return cmd.Run()
	}
}

// Abort interrompt un rollout canary et ramène tout le trafic sur la version stable.
func Abort(run Runner, rollout, namespace string, dryRun bool, out io.Writer) error {
	args := []string{"argo", "rollouts", "abort", rollout, "--namespace", namespace}
	if dryRun {
		fmt.Fprintf(out, "[simulation] kubectl %v\n", args)
		return nil
	}
	return run("kubectl", args...)
}

// Promote fait passer le canary à l'étape suivante.
func Promote(run Runner, rollout, namespace string, dryRun bool, out io.Writer) error {
	args := []string{"argo", "rollouts", "promote", rollout, "--namespace", namespace}
	if dryRun {
		fmt.Fprintf(out, "[simulation] kubectl %v\n", args)
		return nil
	}
	return run("kubectl", args...)
}
