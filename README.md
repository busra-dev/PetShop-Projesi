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

## AI danışmanı

`ai-service/` klasörü FastAPI uygulamasını, Türkçe niyet veri setini ve Docker yapılandırmasını içerir. Spring Boot servisi AI modeline Compose ağı üzerinden bağlanır.
