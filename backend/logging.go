package main

import (
	"log"
	"net/http"
)

func serverError(w http.ResponseWriter, err error, message string) {
	log.Printf("[ERROR] %s: %v\n", message, err)
	http.Error(w, err.Error(), http.StatusInternalServerError)
}

func clientError(w http.ResponseWriter, status int, message string) {
	log.Printf("[CLIENT ERROR] of status %d: %s\n", status, message)
	http.Error(w, message, status)
}
