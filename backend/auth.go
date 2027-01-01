package main

import (
	"crypto/rand"
	"crypto/subtle"
	"encoding/base64"
	"errors"
	"net/mail"
	"os"
	"strings"
	"time"

	"github.com/gofiber/fiber/v2"
	"github.com/gofiber/fiber/v2/middleware/limiter"
	"github.com/golang-jwt/jwt/v5"
	"github.com/google/uuid"
	"golang.org/x/crypto/argon2"
	"gorm.io/gorm"
)

type User struct {
	ID           string    `gorm:"primaryKey;size:36" json:"id"`
	Name         string    `gorm:"size:60;not null" json:"name"`
	Email        string    `gorm:"size:191;uniqueIndex;not null" json:"email"`
	PasswordHash string    `gorm:"size:255;not null" json:"-"`
	CreatedAt    time.Time `json:"created_at"`
}

type credentials struct {
	Name     string `json:"name"`
	Email    string `json:"email"`
	Password string `json:"password"`
}

// loadSecret reads the JWT key from JWT_SECRET, or creates one in .jwt_secret.
func loadSecret() ([]byte, error) {
	if s := os.Getenv("JWT_SECRET"); s != "" {
		return []byte(s), nil
	}
	if b, err := os.ReadFile(".jwt_secret"); err == nil && len(b) >= 32 {
		return b, nil
	}
	raw := make([]byte, 32)
	if _, err := rand.Read(raw); err != nil {
		return nil, err
	}
	s := []byte(base64.RawStdEncoding.EncodeToString(raw))
	return s, os.WriteFile(".jwt_secret", s, 0600)
}

func argon(password string, salt []byte) []byte {
	return argon2.IDKey([]byte(password), salt, 2, 19*1024, 1, 32)
}

func hashPassword(password string) (string, error) {
	salt := make([]byte, 16)
	if _, err := rand.Read(salt); err != nil {
		return "", err
	}
	enc := base64.RawStdEncoding
	return enc.EncodeToString(salt) + "$" + enc.EncodeToString(argon(password, salt)), nil
}

func checkPassword(password, stored string) bool {
	saltPart, hashPart, ok := strings.Cut(stored, "$")
	if !ok {
		return false
	}
	salt, err1 := base64.RawStdEncoding.DecodeString(saltPart)
	want, err2 := base64.RawStdEncoding.DecodeString(hashPart)
	return err1 == nil && err2 == nil && subtle.ConstantTimeCompare(argon(password, salt), want) == 1
}

func fail(c *fiber.Ctx, status int, message string) error {
	return c.Status(status).JSON(fiber.Map{"error": message})
}

func registerAuthRoutes(app *fiber.App, db *gorm.DB, secret []byte) {
	limit := limiter.New(limiter.Config{Max: 10, Expiration: time.Minute})
	dummy, _ := hashPassword("dummy-password")

	respond := func(c *fiber.Ctx, status int, u User) error {
		token, err := jwt.NewWithClaims(jwt.SigningMethodHS256, jwt.RegisteredClaims{
			Subject:   u.ID,
			ExpiresAt: jwt.NewNumericDate(time.Now().Add(24 * time.Hour)),
		}).SignedString(secret)
		if err != nil {
			return fail(c, 500, "gagal membuat token")
		}
		return c.Status(status).JSON(fiber.Map{"user": u, "access_token": token})
	}

	app.Post("/api/v1/auth/register", limit, func(c *fiber.Ctx) error {
		var in credentials
		if err := c.BodyParser(&in); err != nil {
			return fail(c, 400, "data tidak valid")
		}
		name := strings.TrimSpace(in.Name)
		email := strings.ToLower(strings.TrimSpace(in.Email))
		address, err := mail.ParseAddress(email)
		if name == "" || len(name) > 60 {
			return fail(c, 400, "nama wajib diisi, maksimal 60 karakter")
		}
		if err != nil || address.Address != email || len(email) > 191 {
			return fail(c, 400, "email tidak valid")
		}
		if len(in.Password) < 8 || len(in.Password) > 128 {
			return fail(c, 400, "password harus 8-128 karakter")
		}
		hash, err := hashPassword(in.Password)
		if err != nil {
			return fail(c, 500, "gagal memproses password")
		}
		user := User{ID: uuid.NewString(), Name: name, Email: email, PasswordHash: hash}
		if err := db.Create(&user).Error; err != nil {
			if errors.Is(err, gorm.ErrDuplicatedKey) {
				return fail(c, 409, "email sudah terdaftar")
			}
			return fail(c, 500, "gagal menyimpan akun")
		}
		return respond(c, 201, user)
	})

	app.Post("/api/v1/auth/login", limit, func(c *fiber.Ctx) error {
		var in credentials
		if err := c.BodyParser(&in); err != nil || len(in.Password) > 128 {
			return fail(c, 400, "data tidak valid")
		}
		var user User
		err := db.Where("email = ?", strings.ToLower(strings.TrimSpace(in.Email))).First(&user).Error
		if err != nil && !errors.Is(err, gorm.ErrRecordNotFound) {
			return fail(c, 500, "database bermasalah")
		}
		stored := user.PasswordHash
		if err != nil {
			stored = dummy // same work whether or not the email exists
		}
		if !checkPassword(in.Password, stored) || err != nil {
			return fail(c, 401, "email atau password salah")
		}
		return respond(c, 200, user)
	})
}
