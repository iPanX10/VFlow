package main

import (
	"errors"
	"strings"
	"unicode/utf8"

	"github.com/gofiber/fiber/v2"
	"github.com/golang-jwt/jwt/v5"
	"gorm.io/gorm"
)

// Note times are Unix milliseconds set by the device.
type Note struct {
	UserID     string `gorm:"primaryKey;size:36" json:"-"`
	ID         string `gorm:"primaryKey;size:36" json:"id"`
	CategoryID string `gorm:"size:36;not null" json:"categoryId"`
	Title      string `gorm:"size:100;not null" json:"title"`
	Content    string `gorm:"type:text;not null" json:"content"`
	IsPinned   bool   `json:"isPinned"`
	Created    int64  `json:"createdAt"`
	Updated    int64  `json:"updatedAt"`
	Deleted    *int64 `json:"deletedAt"`
}

// userID returns the account behind the request's token, or "" if invalid.
func userID(c *fiber.Ctx, secret []byte) string {
	raw, ok := strings.CutPrefix(c.Get("Authorization"), "Bearer ")
	if !ok {
		return ""
	}
	claims := jwt.RegisteredClaims{}
	_, err := jwt.ParseWithClaims(raw, &claims,
		func(*jwt.Token) (any, error) { return secret, nil },
		jwt.WithValidMethods([]string{"HS256"}), jwt.WithExpirationRequired())
	if err != nil {
		return ""
	}
	return claims.Subject
}

func validNote(n Note) bool {
	return n.ID != "" && len(n.ID) <= 36 && len(n.CategoryID) <= 36 &&
		utf8.RuneCountInString(n.Title) <= 100 && utf8.RuneCountInString(n.Content) <= 10000
}

// The newest change wins. The reply holds every note of the account.
func registerSyncRoutes(app *fiber.App, db *gorm.DB, secret []byte) {
	app.Post("/api/v1/sync/notes", func(c *fiber.Ctx) error {
		uid := userID(c, secret)
		if uid == "" {
			return fail(c, 401, "sesi habis, masuk lagi")
		}
		var in struct {
			Notes []Note `json:"notes"`
		}
		if err := c.BodyParser(&in); err != nil {
			return fail(c, 400, "data tidak valid")
		}
		for _, n := range in.Notes {
			if !validNote(n) {
				return fail(c, 400, "ada catatan yang tidak valid")
			}
		}

		all := []Note{}
		err := db.Transaction(func(tx *gorm.DB) error {
			for _, n := range in.Notes {
				n.UserID = uid
				var old Note
				err := tx.Where("user_id = ? AND id = ?", uid, n.ID).First(&old).Error
				switch {
				case errors.Is(err, gorm.ErrRecordNotFound):
					err = tx.Create(&n).Error
				case err == nil && n.Updated > old.Updated:
					err = tx.Save(&n).Error
				}
				if err != nil {
					return err
				}
			}
			return tx.Where("user_id = ?", uid).Find(&all).Error
		})
		if err != nil {
			return fail(c, 500, "gagal sinkronisasi")
		}
		return c.JSON(fiber.Map{"notes": all})
	})
}
