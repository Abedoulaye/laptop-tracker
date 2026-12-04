package main

import (
	"log"
	"net/http"
)

func clientError(w http.ResponseWriter, message string, status int) {
	log.Printf("[CLIENT ERROR] of stauts %d: %s\n", status, message)
	http.Error(w, message, status)
}

func serverError(w http.ResponseWriter, err error, message string) {
	log.Printf("[SERVER ERROR] %s: %v\n", message, err)
	http.Error(w, err.Error(), http.StatusInternalServerError)
}
