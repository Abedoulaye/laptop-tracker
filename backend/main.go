package main

import (
	"context"
	"log"
	"net/http"
	"os"
	"time"
)

func main() {

	mux := http.NewServeMux()

	srv := &http.Server{
		Addr:    ":" + os.Getenv("ADDRESS"),
		Handler: corsMiddleware(mux),
	}

	mux.HandleFunc("POST /insert", dbInsert)
	mux.HandleFunc("GET /prices", getPrices)

	go func() {
		collectAndInsert(context.Background()) // run once at startup
		t := time.NewTicker(6 * time.Hour)
		defer t.Stop()
		for range t.C {
			collectAndInsert(context.Background())
		}
	}()
	log.Fatal(srv.ListenAndServe())
}
