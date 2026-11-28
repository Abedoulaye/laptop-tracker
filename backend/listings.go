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

	var batch []GpuListing
	if err := json.NewDecoder(r.Body).Decode(&batch); err != nil {
		clientError(w, http.StatusBadRequest, "error decoding the batch of gpu listings")
		return
	}

	for _, b := range batch {
		if err := db.QueryRow(ctx); err != nil {
			
		}
	}
}
