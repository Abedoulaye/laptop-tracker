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
		if err := collectAndInsert(context.Background()); err != nil {
			log.Printf("Error during collect and insert in main.go: %v\n", err)
			// this is here because our collectAndInsert doesn't log errors
		} // run once at startup
		t := time.NewTicker(6 * time.Hour)
		defer t.Stop()
		for range t.C {
			if err := collectAndInsert(context.Background()); err != nil {
				log.Printf("Error during collect and insert (ticker): %v\n", err)
			}
		}
	}()
	log.Fatal(srv.ListenAndServe())
}
