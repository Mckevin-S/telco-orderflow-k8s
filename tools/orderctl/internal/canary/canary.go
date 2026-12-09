// Package canary décide si une version canary peut être promue, à partir des métriques Prometheus.
package canary

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"strconv"
	"time"
)

// Thresholds sont les seuils d'acceptation d'un canary.
type Thresholds struct {
	MaxErrorRate  float64       // part de réponses 5xx, ex. 0.01 = 1 %
	MaxP95Latency time.Duration // latence au 95e centile
	MinRequests   float64       // trafic minimal pour que la mesure soit significative
}

// Metrics sont les mesures relevées sur la fenêtre d'analyse.
type Metrics struct {
	Requests   float64
	ErrorRate  float64
	P95Latency time.Duration
}

// Verdict est le résultat de l'analyse.
type Verdict struct {
	Promote bool
	Reasons []string
}

// Evaluate applique les seuils. Sans trafic suffisant, le canary n'est pas promu (prudence).
func Evaluate(m Metrics, t Thresholds) Verdict {
	var reasons []string
	if m.Requests < t.MinRequests {
		reasons = append(reasons, fmt.Sprintf("trafic insuffisant : %.0f requêtes (minimum %.0f)", m.Requests, t.MinRequests))
	}
	if m.ErrorRate > t.MaxErrorRate {
		reasons = append(reasons, fmt.Sprintf("taux d'erreur %.2f %% > %.2f %%", m.ErrorRate*100, t.MaxErrorRate*100))
	}
	if m.P95Latency > t.MaxP95Latency {
		reasons = append(reasons, fmt.Sprintf("latence p95 %s > %s", m.P95Latency, t.MaxP95Latency))
	}
	return Verdict{Promote: len(reasons) == 0, Reasons: reasons}
}

// Prometheus interroge l'API HTTP de Prometheus.
type Prometheus struct {
	BaseURL string
	Client  *http.Client
}

// Queries construit les requêtes PromQL pour une application et une fenêtre données.
func Queries(app, track, window string) (requests, errors, p95 string) {
	sel := fmt.Sprintf(`application=%q,rollouts_pod_template_hash=~".+",track=%q`, app, track)
	requests = fmt.Sprintf(`sum(increase(http_server_requests_seconds_count{%s}[%s]))`, sel, window)
	errors = fmt.Sprintf(`sum(increase(http_server_requests_seconds_count{%s,status=~"5.."}[%s]))`, sel, window)
	p95 = fmt.Sprintf(`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{%s}[%s])))`, sel, window)
	return
}

// Collect relève les métriques du canary.
func (p Prometheus) Collect(ctx context.Context, app, track, window string) (Metrics, error) {
	qReq, qErr, qP95 := Queries(app, track, window)
	requests, err := p.scalar(ctx, qReq)
	if err != nil {
		return Metrics{}, err
	}
	errors, err := p.scalar(ctx, qErr)
	if err != nil {
		return Metrics{}, err
	}
	p95, err := p.scalar(ctx, qP95)
	if err != nil {
		return Metrics{}, err
	}
	rate := 0.0
	if requests > 0 {
		rate = errors / requests
	}
	return Metrics{Requests: requests, ErrorRate: rate, P95Latency: time.Duration(p95 * float64(time.Second))}, nil
}

type promResponse struct {
	Status string `json:"status"`
	Data   struct {
		Result []struct {
			Value [2]any `json:"value"`
		} `json:"result"`
	} `json:"data"`
	Error string `json:"error"`
}

func (p Prometheus) scalar(ctx context.Context, query string) (float64, error) {
	client := p.Client
	if client == nil {
		client = &http.Client{Timeout: 10 * time.Second}
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, p.BaseURL+"/api/v1/query?query="+url.QueryEscape(query), nil)
	if err != nil {
		return 0, err
	}
	res, err := client.Do(req)
	if err != nil {
		return 0, fmt.Errorf("prometheus injoignable : %w", err)
	}
	defer res.Body.Close()
	var body promResponse
	if err := json.NewDecoder(res.Body).Decode(&body); err != nil {
		return 0, fmt.Errorf("réponse prometheus illisible : %w", err)
	}
	if body.Status != "success" {
		return 0, fmt.Errorf("requête refusée par prometheus : %s", body.Error)
	}
	if len(body.Data.Result) == 0 {
		return 0, nil // aucune série : pas de trafic
	}
	raw, ok := body.Data.Result[0].Value[1].(string)
	if !ok {
		return 0, fmt.Errorf("valeur inattendue : %v", body.Data.Result[0].Value[1])
	}
	if raw == "NaN" {
		return 0, nil
	}
	return strconv.ParseFloat(raw, 64)
}
