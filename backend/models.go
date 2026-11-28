package main

import "time"

type GpuListing struct {
	Source    string    `json:"source"`
	URL       string    `json:"url"`
	Brand     string    `json:"brand"`
	Model     string    `json:"model"`
	VramGB    int       `json:"vramGb"`
	Price     float64   `json:"price"`
	Currency  string    `json:"currency"`
	InStock   bool      `json:"inStock"`
	ScrapedAt time.Time `json:"scrapedAt"`
}
