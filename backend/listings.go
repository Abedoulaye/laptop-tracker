package main

import (
	"context"
	"encoding/json"
	"net/http"
	"time"
)

func ingest(w http.ResponseWriter, r *http.Request) {
	ctx, cancel := context.WithTimeout(r.Context(), 15*time.Second)
	defer cancel()
	if r.Method != http.MethodPost {
		http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
		return
	}
	var batch []GpuListing
	if err := json.NewDecoder(r.Body).Decode(&batch); err != nil {
		clientError(w, http.StatusBadRequest, "error decoding the batch of gpu listings")
		return
	}
	if len(batch) == 0 {
		w.WriteHeader(http.StatusNoContent)
		return
	}

	for _, b := range batch {
		if err := db.QueryRow(ctx, "INSERT INTO listings", b); err != nil { // here so errors stop for now

		}
	}
}
