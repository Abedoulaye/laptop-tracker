package main

import (
	"log"
	"net/http"
	"os"
)

func main() {

	mux := http.NewServeMux()

	srv := &http.Server{
		Addr:    ":" + os.Getenv("ADDRESS"),
		Handler: corsMiddleware(mux),
	}

	mux.HandleFunc("POST /insert", dbInsert)
	mux.HandleFunc("GET /prices", getPrices)

	log.Fatal(srv.ListenAndServe())
}
