package main

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"os"
	"strconv"
	"strings"
	"time"
)

var httpClient = &http.Client{
	Timeout: 10 * time.Second,
}

type SearchResponse struct {
	Total         int           `json:"total"`
	Limit         int           `json:"limit"`
	Offset        int           `json:"offset"`
	ItemSummaries []ItemSummary `json:"itemSummaries"`
}

type Price struct {
	Value    string `json:"value"` // "120.00" — string, not int
	Currency string `json:"currency"`
}

type ItemSummary struct {
	ItemID        string   `json:"itemId"` // "v1|123|0" — string, not int
	Title         string   `json:"title"`
	Price         Price    `json:"price"`
	Condition     string   `json:"condition"`
	ConditionID   string   `json:"conditionId"`
	BuyingOptions []string `json:"buyingOptions"`
	ItemWebURL    string   `json:"itemWebUrl"`
}

func getAccessToken(ctx context.Context) (string, error) {
	form := url.Values{} // makes a map
	form.Set("grant_type", "client_credentials")
	form.Set("scope", "https://api.ebay.com/oauth/api_scope")

	req, err := http.NewRequestWithContext(ctx, http.MethodPost, "https://api.sandbox.ebay.com/identity/v1/oauth2/token", strings.NewReader(form.Encode()))
	if err != nil {
		return "", err
	}
	req.Header.Set("Content-Type", "application/x-www-form-urlencoded")
	req.SetBasicAuth(os.Getenv("APP_ID"), os.Getenv("CERT_ID"))

	resp, err := httpClient.Do(req)
	if err != nil {
		return "", err
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return "", fmt.Errorf("error of 1status %d", resp.StatusCode)
	}

	var tokenResponse struct {
		AccessToken string `json:"access_token"`
		ExpiresIn   int    `json:"expires_in"`
	}
	if err := json.NewDecoder(resp.Body).Decode(&tokenResponse); err != nil {
		return "", err
	}
	return tokenResponse.AccessToken, nil

}

func fetch(ctx context.Context, apiURL string, accessToken string) ([]ItemSummary, error) {

	req, err := http.NewRequestWithContext(ctx, http.MethodGet, apiURL, nil)
	if err != nil {
		return nil, fmt.Errorf("Error creating request %v", err)
	}

	req.Header.Set("Authorization", "Bearer "+accessToken)

	resp, err := httpClient.Do(req) // http.NewRequestWithContext only builds the request in memory
	if err != nil {
		return nil, fmt.Errorf("%v", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return nil, fmt.Errorf("unexpected status: %d", resp.StatusCode)
	}

	var sr SearchResponse
	if err := json.NewDecoder(resp.Body).Decode(&sr); err != nil {
		return nil, fmt.Errorf("Error occured decoding product: %w", err)
	}

	return sr.ItemSummaries, nil

}

func collectAndInsert(ctx context.Context) error {
	urls := map[string]string{
		"thinkpads":      "https://api.sandbox.ebay.com/buy/browse/v1/item_summary/search?q=thinkpad&category_ids=177&filter=price:[61..140],buyingOptions:{FIXED_PRICE},conditions:{NEW|NEW_OTHER|CERTIFIED_REFURBISHED|EXCELLENT_REFURBISHED|VERY_GOOD_REFURBISHED|GOOD_REFURBISHED|USED}&limit=200",
		"dell_latitudes": "https://api.sandbox.ebay.com/buy/browse/v1/item_summary/search?q=dell+latitude&category_ids=177&filter=price:[61..140],buyingOptions:{FIXED_PRICE},conditions:{NEW|NEW_OTHER|CERTIFIED_REFURBISHED|EXCELLENT_REFURBISHED|VERY_GOOD_REFURBISHED|GOOD_REFURBISHED|USED}&limit=200",
		"hp_elitebooks":  "https://api.sandbox.ebay.com/buy/browse/v1/item_summary/search?q=hp+elitebook&category_ids=177&filter=price:[61..140],buyingOptions:{FIXED_PRICE},conditions:{NEW|NEW_OTHER|CERTIFIED_REFURBISHED|EXCELLENT_REFURBISHED|VERY_GOOD_REFURBISHED|GOOD_REFURBISHED|USED}&limit=200",
	}

	accessToken, err := getAccessToken(ctx)
	if err != nil {
		return fmt.Errorf("Error getting access token: %v", err)
	}

	var lastError error //  this is used since if an error occurs in an error laptop the later laptop will not be inserted and will be abondoned
	for table, url := range urls {
		items, err := fetch(ctx, url, accessToken)
		if err != nil {
			lastError = fmt.Errorf("Error fetching table %s: %v", table, err)
			continue
		}
		for _, item := range items {
			price, _ := strconv.ParseFloat(item.Price.Value, 64)
			SQL := fmt.Sprintf("INSERT INTO %s (item_id, title, price_value, condition, collected_at) VALUES ($1, $2, $3, $4, $5)", table)
			_, err := db.Exec(ctx, SQL, item.ItemID, item.Title, price, item.Condition, time.Now())
			if err != nil {
				lastError = fmt.Errorf("error inserting into table %s: %v", table, err)
				continue
			}
		}
	}
	return lastError
}

func dbInsert(w http.ResponseWriter, r *http.Request) {
	ctx, cancel := context.WithTimeout(r.Context(), 15*time.Second)
	defer cancel()

	if err := collectAndInsert(ctx); err != nil {
		serverError(w, err, "error during collection and insert")
		return
	}
	w.WriteHeader(http.StatusOK)
}
