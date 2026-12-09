// Package gateway lit l'état de la migration et des commandes via la passerelle.
package gateway

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"time"
)

type Route struct {
	Feature string `json:"feature"`
	Path    string `json:"path"`
	Target  string `json:"target"`
}

type MigrationStatus struct {
	Routes          []Route `json:"routes"`
	Migrated        int     `json:"migrated"`
	Total           int     `json:"total"`
	ProgressPercent int     `json:"progressPercent"`
}

type Order struct {
	ID            string   `json:"id"`
	Status        string   `json:"status"`
	History       []string `json:"history"`
	LineID        *string  `json:"lineId"`
	FailureReason *string  `json:"failureReason"`
}

type Client struct {
	BaseURL string
	HTTP    *http.Client
}

func (c Client) http() *http.Client {
	if c.HTTP != nil {
		return c.HTTP
	}
	return &http.Client{Timeout: 10 * time.Second}
}

func (c Client) getJSON(ctx context.Context, path string, out any) error {
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, c.BaseURL+path, nil)
	if err != nil {
		return err
	}
	res, err := c.http().Do(req)
	if err != nil {
		return fmt.Errorf("passerelle injoignable : %w", err)
	}
	defer res.Body.Close()
	if res.StatusCode == http.StatusNotFound {
		return ErrNotFound
	}
	if res.StatusCode >= 300 {
		return fmt.Errorf("passerelle : statut %d sur %s", res.StatusCode, path)
	}
	return json.NewDecoder(res.Body).Decode(out)
}

var ErrNotFound = fmt.Errorf("ressource introuvable")

func (c Client) Migration(ctx context.Context) (MigrationStatus, error) {
	var s MigrationStatus
	return s, c.getJSON(ctx, "/migration/routes", &s)
}

func (c Client) Order(ctx context.Context, id string) (Order, error) {
	var o Order
	return o, c.getJSON(ctx, "/api/orders/"+url.PathEscape(id), &o)
}

// StuckStatuses sont les états où une commande attend un participant.
var StuckStatuses = map[string]string{
	"PENDING_ELIGIBILITY":  "éligibilité",
	"PENDING_PROVISIONING": "provisioning",
	"PENDING_BILLING":      "facturation",
	"COMPENSATING":         "suppression de la ligne",
}
