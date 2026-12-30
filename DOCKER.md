# PetShop'i Docker ile çalıştırma

## İlk çalıştırma

1. Docker Desktop'ı açın.
2. Proje kökünde `.env.example` dosyasını `.env` adıyla kopyalayın ve `MYSQL_ROOT_PASSWORD` değerini yerel geliştirme için size özel bir parolayla değiştirin:

   ```powershell
   Copy-Item .env.example .env
   ```

3. Ardından proje kökünde çalıştırın:

   ```powershell
   docker compose up --build
   ```

4. Uygulamayı `http://localhost:8080` adresinde açın.

Compose; Spring Boot uygulamasını, MySQL veritabanını ve PyCharm'daki PetShop Python danışmanını ayrı servisler olarak başlatır. Uygulama konteyneri MySQL'e `db`, AI servisine `ai` adıyla bağlanır. MySQL verileri `petshop_mysql_data` adlı kalıcı volume'da saklanır.

## Kapatma ve günlükler

```powershell
docker compose down
docker compose logs -f app ai db
```

`docker compose down` konteynerleri durdurur; veritabanı volume'unu silmez.

## E-posta ayarı

Şifre sıfırlama e-postalarını gerçekten göndermek için SMTP bilgilerini `.env` dosyasına ekleyip Compose `app.environment` bölümüne `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` ve ilgili STARTTLS değişkenlerini tanımlayın. Bu bilgiler kaynak koda veya Docker imajına yazılmamalıdır.

## Iyzico ödeme ayarı

Iyzico Checkout Form kullanılır. Yerel deneme için `.env` dosyasına Iyzico sandbox `IYZICO_API_KEY` ve `IYZICO_SECRET_KEY` değerlerini ekleyin. `IYZICO_BASE_URL` varsayılan olarak `https://sandbox-api.iyzipay.com` adresidir. Canlı ödemeye geçerken Iyzico üretim bilgileri ile `https://api.iyzipay.com` kullanın. API anahtarlarını kaynak koduna eklemeyin.

Iyzico, ödeme sonrasında kullanıcının tarayıcısını `PETSHOP_SITE_URL/odeme/iyzico/callback` adresine POST ile döndürür. Bu callback sağlayıcı tarafından erişilebilir bir HTTPS adresinde olmalıdır. `localhost` üzerinde form başlatma denenebilir, ancak iyzico yerel makineye dönemeyeceği için uçtan uca ödeme testi tamamlanamaz. Sandbox uçtan uca denemesinde HTTPS tüneli veya test sunucusu kullanıp `PETSHOP_SITE_URL` değerini o adrese ayarlayın.

Üye işyeri panelinde Instant Fraud Notifications (IFN) callback adresini `https://<alan-adınız>/odeme/iyzico/fraud-callback` olarak tanımlayın. Ödeme ilk kontrolde incelemeye düşerse sipariş beklemede kalır. IFN bildirimi geldiğinde uygulama bildirime doğrudan güvenmez, payment ID ile iyzico'dan son durumu tekrar alıp imza ve tutarları doğrular. Yalnızca doğrulanan onay siparişi hazırlar. Ret sonucu stok rezervasyonunu geri bırakır.
