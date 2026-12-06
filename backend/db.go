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
		slog.Error("No .env file detected")
	}

	config, err := pgxpool.ParseConfig("")
	if err != nil {
		log.Fatalf("Error occured during the Parse Config function: %v", err)
		return
	}

	config.ConnConfig.User = os.Getenv("DB_USER")
	config.ConnConfig.Password = os.Getenv("DB_PASSWORD")
	config.ConnConfig.Host = os.Getenv("DB_HOST")
	config.ConnConfig.Database = os.Getenv("DATABASE")
	port, err := strconv.Atoi(os.Getenv("DB_PORT"))
	if err != nil {
		log.Fatalf("Invalid port: %v", err)
		return
	}
	config.ConnConfig.Port = uint16(port)

	pool, err := pgxpool.NewWithConfig(context.Background(), config)
	if err != nil {
		log.Fatalf("Error creating connection pool: %v", err)
		return
	}
	db = pool
}
