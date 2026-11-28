package main

import (
	"context"
	"log"
	"log/slog"
	"os"
	"strconv"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/joho/godotenv"
)

var db *pgxpool.Pool

func init() {
	if err := godotenv.Load(); err != nil {
		slog.Error(".env file not found")
	}

	config, err := pgxpool.ParseConfig("")
	if err != nil {
		log.Fatal(err)
	}

	config.ConnConfig.User = os.Getenv("DB_USER")
	config.ConnConfig.Password = os.Getenv("DB_PASSWORD")
	config.ConnConfig.Host = os.Getenv("DB_HOST")
	port, err := strconv.Atoi(os.Getenv("DB_PORT"))
	if err != nil {
		log.Fatalf("Error parsing port: %v", err)
	}
	config.ConnConfig.Port = uint16(port)
	config.ConnConfig.Database = os.Getenv("DATABASE")

	pool, err := pgxpool.NewWithConfig(context.Background(), config)
	if err != nil {
		log.Fatalf("Unable to create connection pool: %v", err)
	}
	db = pool
}
