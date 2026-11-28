package main

import (
	"log"
	"net/http"
	"os"
)

func main() {
	mux := http.NewServeMux()

	srv := &http.Server{
		Handler: mux,
		Addr:    ":" + os.Getenv("DB_PORT"),
	}

	log.Fatal(srv.ListenAndServe())
}
