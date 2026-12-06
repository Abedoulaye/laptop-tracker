package main

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"strconv"
	"time"
)

var validTables = map[string]bool{
	"thinkpads":      true,
	"dell_latitudes": true,
	"hp_elitebooks":  true,
}

var tableFilters = map[string]string{
	"thinkpads":      "title ILIKE '%thinkpad%'",
	"dell_latitudes": "title ILIKE '%latitude%'",
	"hp_elitebooks":  "title ILIKE '%elitebook%'",
}

type PriceSnapshot struct {
	ItemID      string    `json:"item_id"`
	Title       string    `json:"title"`
	PriceValue  float64   `json:"price_value"`
	Condition   string    `json:"condition"`
	CollectedAt time.Time `json:"collected_at"`
}

func getPrices(w http.ResponseWriter, r *http.Request) {
	ctx, cancel := context.WithTimeout(r.Context(), 15*time.Second)
	defer cancel()

	table := r.URL.Query().Get("table")
	if !validTables[table] {
		clientError(w, "invalid request", http.StatusBadRequest)
		return
	}
	days := 90
	if d := r.URL.Query().Get("days"); d != "" {
		if n, err := strconv.Atoi(d); err == nil && n > 0 && n <= 365 {
			days = n
		}
	}
	sql := fmt.Sprintf(`SELECT item_id, title, price_value, condition, collected_at FROM %s	WHERE condition NOT ILIKE '%%parts%%' AND %s AND collected_at > NOW() - INTERVAL '%d days' ORDER BY collected_at DESC`,
		table, tableFilters[table], days)
	rows, err := db.Query(ctx, sql)
	if err != nil {
		if errors.Is(err, context.Canceled) {
			return
		}
		serverError(w, err, "db query failed in getPrices function")
		return
	}
	defer rows.Close()

	res := []PriceSnapshot{}
	for rows.Next() {
		var p PriceSnapshot
		if err := rows.Scan(&p.ItemID, &p.Title, &p.PriceValue, &p.Condition, &p.CollectedAt); err != nil {
			if errors.Is(err, context.Canceled) {
				return
			}
			serverError(w, err, "error during scan")
			return
		}
		res = append(res, p)
	}

	if err := rows.Err(); err != nil {
		if errors.Is(err, context.Canceled) {
			return
		}
		serverError(w, err, "error interating over products")
		return
	}

	w.Header().Set("Content-Type", "application/json")
	json.NewEncoder(w).Encode(res)

}
