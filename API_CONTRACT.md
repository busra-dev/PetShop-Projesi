# PetShop mobil API sözleşmesi

Temel URL `/api` önekini kullanır. JSON istek ve yanıtlarında UTF-8 kullanılır. Kimlik doğrulamalı uçlar `Authorization: Bearer <accessToken>` başlığını bekler. Mobil API stateless çalışır, web form oturumundan ve CSRF çerezinden bağımsızdır.

## Kimlik doğrulama

### `POST /api/auth/register`

İstek gövdesi

```json
{
  "eposta": "kullanici@example.com",
  "sifre": "en-az-alti-karakter",
  "ad": "Ada",
  "soyad": "Yılmaz"
}
```

E-posta ve şifre zorunludur. Şifre en az 6, en çok 100 karakter olmalıdır. Rol sunucu tarafından `MUSTERI` atanır. Başarılı yanıtta `201` ve token yanıtı döner. E-posta kayıtlıysa `409` döner.

### `POST /api/auth/login`

İstek gövdesi kayıt isteğiyle aynı alanlardan `eposta` ve `sifre` alanlarını içerir. Başarıda `200`, hatalı kimlik bilgileri veya pasif hesapta `401` döner.

Token yanıtı

```json
{
  "accessToken": "eyJ...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "refreshToken": "random-opaque-value",
  "refreshExpiresIn": 2592000,
  "kullanici": {
    "id": 12,
    "ad": "Ada",
    "soyad": "Yılmaz",
    "eposta": "kullanici@example.com",
    "rol": "MUSTERI"
  }
}
```

Erişim tokenı 15 dakika geçerlidir. Yenileme tokenı 30 gün geçerlidir ve veritabanında yalnızca SHA-256 özeti saklanır. Yenileme tokenını mobil işletim sisteminin güvenli deposunda saklayın.

### `POST /api/auth/refresh`

İstek gövdesi `{"refreshToken":"..."}` biçimindedir. Geçerli bir tokenı tek kullanımlık olarak tüketir ve yeni erişim/yeni yenileme tokenı döndürür. Eski yenileme tokenı tekrar kullanılamaz. Geçersiz, tüketilmiş, pasif hesaba ait veya süresi dolmuş token için `401` döner.

### `POST /api/auth/logout`

İstek gövdesi `{"refreshToken":"..."}` biçimindedir. Yenileme tokenını sunucuda iptal eder ve `204` döner. İstemci ayrıca iki tokenı da güvenli depolamadan silmelidir. Erişim tokenı JWT olduğu için çıkıştan sonra en fazla 15 dakika daha geçerli kalabilir.

### `GET /api/auth/me`

Bearer token gerekir. Oturum açmış kullanıcının güvenli profil özetini döner.

## Ürün ve alışveriş

| Metot ve yol | Erişim | İşlev |
| --- | --- | --- |
| `GET /api/urunler` | Herkese açık | Ürünleri listeler |
| `GET /api/urunler/{id}` | Herkese açık | Ürün ayrıntısı |
| `GET /api/urunler/kategori/{kategoriId}` | Herkese açık | Kategori ürünleri |
| `GET /api/kategoriler` | Herkese açık | Kategorileri listeler |
| `GET /api/kategoriler/{id}` | Herkese açık | Kategori ayrıntısı |
| `GET /api/sepet` | Token gerekir | Kullanıcının sepeti |
| `POST /api/sepet/ekle?urunId={id}&miktar={adet}` | Token gerekir | Sepete ekler |
| `PUT /api/sepet/urun/{urunId}` | Token gerekir | `{"miktar": 2}` gövdesiyle miktar belirler. 0 ürünü çıkarır |
| `DELETE /api/sepet/urun/{urunId}` | Token gerekir | Ürünü sepetten çıkarır |
| `POST /api/siparisler/olustur` | Token gerekir | Ödeme onayı olmadan sipariş oluşturulmasını engellemek için `409` döner. Web ödeme akışını kullanın |
| `GET /api/siparisler` | Token gerekir | Kullanıcının siparişlerini listeler |
| `POST /api/danisman/sor` | Herkese açık | `{"mesaj":"..."}` ile danışmana soru sorar |

Ürün ve kategori yazma işlemleri yalnızca `ADMIN` tokenıyla yapılabilir. Sepet ve siparişler token içindeki e-posta üzerinden kullanıcıya bağlanır. İstekten kullanıcı kimliği alınmaz.

## Hata ve istemci davranışı

- `400` geçersiz gövde, stok veya iş kuralı hatasıdır. Mevcut yanıtlar çoğunlukla `{"hata":"..."}` biçimindedir.
- Korunan bir uçtan `401` gelince istemci yenileme isteğini tekil olarak çalıştırıp ilk isteği yeni erişim tokenıyla bir kez tekrarlamalıdır. Yenileme de `401` dönerse tokenları silip tekrar giriş istemelidir. Paralel istekler için aynı anda birden fazla yenileme isteği göndermeyin.
- `403` kimlik doğrulanmıştır fakat rol yeterli değildir.
- `404` kaynak bulunamadı, `409` çakışma veya stok iş kuralı, `503` AI servisinin erişilemez olmasıdır.
- Web ödeme akışı Iyzico Checkout Form kullanır. Iyzico callback’i sunucu tarafında tekrar sorgulanır ve imza, sipariş eşleşmesi, sepet ve tutar kontrol edilmeden sipariş `Hazırlanıyor` durumuna alınmaz. Mobil API için ödeme başlatma uçları henüz eklenmemiştir.
- Ürün ve sepet yanıtları JPA entity biçimindedir. Mobil arayüz bu alanları kullanabilir, ancak sürümlü ve kararlı DTO sözleşmesi olarak henüz ayrıştırılmamıştır.

## Güvenlik notları

Yenileme tokenını mobil işletim sisteminin güvenli depolamasında saklayın. Uygulama günlüklerine, analitik olaylarına veya hata raporlarına koymayın. Şifre sıfırlanınca tüm yenileme tokenları iptal edilir. Hesap yönetici tarafından pasif edilirse yeni yenileme reddedilir, daha önce verilmiş erişim tokenı kendi 15 dakikalık ömrü dolana kadar çalışabilir. Üretimde yalnızca HTTPS kullanın. CORS, yerel mobil istemciler için gerekmiyor. WebView veya tarayıcı tabanlı istemci farklı bir origin kullanacaksa izin listeli CORS ayrıca tanımlanmalıdır.
