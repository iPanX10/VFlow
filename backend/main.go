package main

import (
	"log"
	"os"

	"github.com/gofiber/fiber/v2"
	"gorm.io/driver/mysql"
	"gorm.io/gorm"
)

func main() {
	dsn := os.Getenv("DB_DSN")
	if dsn == "" {
		dsn = "root:@tcp(127.0.0.1:3306)/vflow?charset=utf8mb4&parseTime=True&loc=UTC"
	}
	db, err := gorm.Open(mysql.Open(dsn), &gorm.Config{TranslateError: true})
	if err != nil {
		log.Fatal("gagal konek database: ", err)
	}
	if err := db.AutoMigrate(&User{}, &Note{}); err != nil {
		log.Fatal("gagal membuat tabel: ", err)
	}
	secret, err := loadSecret()
	if err != nil {
		log.Fatal("gagal menyiapkan secret: ", err)
	}

	app := fiber.New()
	app.Get("/api/v1/health", func(c *fiber.Ctx) error {
		sqlDB, err := db.DB()
		if err != nil || sqlDB.Ping() != nil {
			return c.Status(503).JSON(fiber.Map{"status": "database mati"})
		}
		return c.JSON(fiber.Map{"status": "ok"})
	})
	registerAuthRoutes(app, db, secret)
	registerSyncRoutes(app, db, secret)

	log.Fatal(app.Listen("127.0.0.1:8080"))
}
