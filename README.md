# PetShop

Spring Boot ile geliştirilmiş evcil hayvan ürünleri mağazası. Python tabanlı AI danışmanı ayrı bir FastAPI servisi olarak çalışır.

## Teknolojiler

- Java 17 ve Spring Boot
- MySQL
- Python, FastAPI ve scikit-learn tabanlı Türkçe AI danışmanı
- Docker Compose

## Docker ile çalıştırma

1. Docker Desktop'ı açın.
2. `.env.example` dosyasını `.env` olarak kopyalayın ve `MYSQL_ROOT_PASSWORD` değerini belirleyin.
3. Proje kökünde çalıştırın:

   ```powershell
   docker compose up --build
   ```

4. Uygulamayı `http://localhost:8080` adresinde açın.

Docker Compose Spring Boot uygulamasını, MySQL veritabanını ve Python AI servisini başlatır. Veritabanı verileri `petshop_mysql_data` adlı kalıcı volume'da saklanır. Ayrıntılı yönergeler için [DOCKER.md](DOCKER.md) dosyasına bakın.

## Mobil API ve AWS

Mobil istemcinin Bearer erişim tokenı ve yenileme tokenı akışı [API_CONTRACT.md](API_CONTRACT.md) içinde belgelenmiştir. AWS'de EC2, RDS ve ALB ile dağıtım taslağı ve ortam değişkenleri için [AWS_DEPLOYMENT.md](AWS_DEPLOYMENT.md) dosyasına, uygulama ve AI servislerini çalıştıran Compose tanımı için `compose.aws.yml` dosyasına bakın.

Web ödeme akışı Iyzico Checkout Form kullanır. Sandbox anahtarlarını `.env` içine ekleyip `IYZICO_BASE_URL=https://sandbox-api.iyzipay.com` kullanın. Geliştirme ve dağıtım notları [DOCKER.md](DOCKER.md) dosyasındadır. Ödeme sonrası siparişler `/siparislerim` sayfasında ve oturum açmış kullanıcının üst menüsünde görünür.

## AI danışmanı

`ai-service/` klasörü FastAPI uygulamasını, Türkçe niyet veri setini ve Docker yapılandırmasını içerir. Spring Boot servisi AI modeline Compose ağı üzerinden bağlanır.
