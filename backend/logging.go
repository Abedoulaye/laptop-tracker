package main

import (
	"log"
	"net/http"
)

func serverError(w http.ResponseWriter, err error, message string) {
	log.Println("[ERROR] %s: %v", message, err)
	http.Error(w, err.Error(), http.StatusInternalServerError)
}

func clientError(w http.ResponseWriter, status int, message string) {
	log.Println("[CLIENT ERROR] of status %d: %s", status, message)
	http.Error(w, message, status)
}
