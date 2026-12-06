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
	port := os.Getenv("ADDRESS")
	srv := &http.Server{
		Addr:    ":" + port,
		Handler: corsMiddleware(mux),
	}

	limiter := newRateLimiter(2, 20)
	mux.HandleFunc("POST /insert", requireAPIKey(dbInsert))
	mux.HandleFunc("GET /prices", limiter.middleware(getPrices))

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

	log.Printf("Serving running on port: %s", port)
	log.Fatal(srv.ListenAndServe())
}

// curl "http://localhost:8080/prices?table=thinkpads"
