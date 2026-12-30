# AWS dağıtım notları

Bu proje EC2 üzerinde Docker Compose ile çalışır. Spring Boot uygulaması ve AI servisi özel Docker ağında kalır. Caddy dışarıdan gelen HTTPS isteklerini uygulamaya iletir. MySQL veritabanı özel erişimli Amazon RDS üzerindedir.

## AWS kaynakları

- EC2 ve RDS aynı VPC'dedir. RDS için Public access kapalıdır.
- EC2 güvenlik grubunda internetten 80 ve 443 portlarına izin verilir. SSH yalnızca yönetici IP adresinden açılır.
- RDS güvenlik grubu MySQL 3306 bağlantısını uygulama EC2'sinden kabul eder. 8080 ve 3306 internetten açılmaz.
- EC2 Elastic IP'si `PETSHOP_HOST` değeridir. `PETSHOP_SITE_URL`, `https://<Elastic-IP>` biçimindedir.
- Caddy, Let's Encrypt'in IP adresi destekli `shortlived` profiliyle yaklaşık 160 saatlik sertifika alır ve sertifikayı otomatik yeniler. Yenileme için EC2'nin çalışır ve 80/443 portlarının dışarıdan erişilebilir olması gerekir.

## Ortam değişkenleri

`compose.aws.yml` aşağıdaki değerleri proje kökündeki `.env` dosyasından alır. `.env` dosyasını Git'e veya dağıtım arşivine eklemeyin. `.env.aws.example` güvenli, boş değerli örnek dosyadır.

- `PETSHOP_HOST` ve `PETSHOP_SITE_URL`
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`
- `IYZICO_API_KEY` ve `IYZICO_SECRET_KEY`
- `IYZICO_BASE_URL`

JDBC adresi şu biçimdedir:

```text
jdbc:mysql://RDS-ENDPOINT:3306/petshop_db?serverTimezone=UTC&sslMode=REQUIRED
```

RDS ana kullanıcı hesabını uygulama ayarlarında kullanmayın. `petshop_db` üzerinde yalnızca uygulamanın ihtiyaç duyduğu yetkilerle `petshopapp` kullanıcısı oluşturun. JWT anahtarı en az 32 rastgele byte olmalıdır. iyzico sandbox anahtarlarını gerçek anahtarlarla karıştırmayın.

## Başlatma ve kontrol

Proje kökünde aşağıdaki komutları çalıştırın:

```bash
docker compose -f compose.aws.yml up -d --build
docker compose -f compose.aws.yml ps
docker compose -f compose.aws.yml logs -f app ai proxy
```

Uygulama sağlık yolu `/actuator/health` olur. Tarayıcı adresi `https://<Elastic-IP>` biçimindedir. HTTPS için Caddy'nin Let's Encrypt sertifikasını alması birkaç dakika sürebilir.

iyzico ödeme callback adresi `https://<Elastic-IP>/odeme/iyzico/callback` olur. Instant Fraud Notifications adresi `https://<Elastic-IP>/odeme/iyzico/fraud-callback` olur. Sandbox ödeme akışını, HTTPS sertifikası geldikten ve iyzico panelinde callback adresi tanımlandıktan sonra deneyin.

## Maliyet ve bilinen sınırlamalar

EC2 ve RDS açık kaldığı sürece AWS kredisi veya hesabı kullanılır. Sunucu kullanılmayacağı zaman kaynakları durdurma veya silme planı yapın. RDS silme koruması etkinse silmeden önce konsolda korumayı kapatmak gerekir.

- RDS sınıfı `db.t4g.micro` ve tek AZ'dir. Yüksek erişilebilirlik veya otomatik failover sağlamaz.
- Veritabanı migration sistemi henüz eklenmedi. Compose, var olan şemayı korumak için Hibernate `update` kullanır.
- Kayıt ve giriş uçlarında IP/hesap bazlı hız sınırı yoktur.
- Mobil uygulama için iyzico ödeme başlatma API'si henüz bulunmuyor. `/api/siparisler/olustur` ödeme atlanmasını önlemek için `409` döndürür.
- Uygulama, AI servisi ve Caddy tek EC2 sunucusunda çalışır. EC2 durursa web ve API erişilemez.
