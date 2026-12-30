package com.busra.petshop.service;

import com.busra.petshop.dto.OdemeBilgisiFormu;
import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.entity.Siparis;
import com.iyzipay.Options;
import com.iyzipay.model.Address;
import com.iyzipay.model.BasketItem;
import com.iyzipay.model.BasketItemType;
import com.iyzipay.model.Buyer;
import com.iyzipay.model.CheckoutForm;
import com.iyzipay.model.CheckoutFormInitialize;
import com.iyzipay.model.Currency;
import com.iyzipay.model.PaymentGroup;
import com.iyzipay.model.Payment;
import com.iyzipay.model.Status;
import com.iyzipay.request.CreateCheckoutFormInitializeRequest;
import com.iyzipay.request.RetrieveCheckoutFormRequest;
import com.iyzipay.request.RetrievePaymentRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class IyzicoOdemeServisi {
    private static final Logger log = LoggerFactory.getLogger(IyzicoOdemeServisi.class);
    private static final DateTimeFormatter IYZICO_TARIH = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SiparisService siparisService;
    private final String apiKey;
    private final String secretKey;
    private final String baseUrl;
    private final String siteUrl;

    public IyzicoOdemeServisi(SiparisService siparisService,
                              @Value("${iyzico.api-key:}") String apiKey,
                              @Value("${iyzico.secret-key:}") String secretKey,
                              @Value("${iyzico.base-url:https://sandbox-api.iyzipay.com}") String baseUrl,
                              @Value("${petshop.site-url:http://localhost:8080}") String siteUrl) {
        this.siparisService = siparisService;
        this.apiKey = apiKey;
        this.secretKey = secretKey;
        this.baseUrl = baseUrl;
        this.siteUrl = siteUrl.replaceAll("/$", "");
    }

    public OdemeFormuBaslat odemeFormuBaslat(Kullanici kullanici, OdemeBilgisiFormu form, String ipAdresi) {
        kimlikBilgileriniKontrolEt();
        Siparis siparis = siparisService.odemeIcinSiparisOlustur(kullanici, form);
        if (siparis == null) {
            throw new IllegalStateException("Sepetiniz boş.");
        }

        try {
            Options options = options();
            CreateCheckoutFormInitializeRequest request = new CreateCheckoutFormInitializeRequest();
            String orderId = siparis.getId().toString();
            BigDecimal total = BigDecimal.valueOf(siparis.getToplamTutar()).setScale(2, RoundingMode.HALF_UP);
            request.setLocale(com.iyzipay.model.Locale.TR.getValue());
            request.setConversationId(orderId);
            request.setPrice(total);
            request.setPaidPrice(total);
            request.setCurrency(Currency.TRY.name());
            request.setBasketId("PETSHOP-" + orderId);
            request.setPaymentGroup(PaymentGroup.PRODUCT.name());
            request.setCallbackUrl(siteUrl + "/odeme/iyzico/callback");
            request.setBuyer(buyer(kullanici, form, ipAdresi));
            request.setShippingAddress(address(form));
            request.setBillingAddress(address(form));
            request.setBasketItems(basketItems(siparis.getId()));

            CheckoutFormInitialize result = CheckoutFormInitialize.create(request, options);
            if (!Status.SUCCESS.getValue().equalsIgnoreCase(result.getStatus())
                    || !result.verifySignature(secretKey)
                    || result.getToken() == null || result.getCheckoutFormContent() == null) {
                siparisService.odemeyiBasarisizIsaretleBySiparisId(siparis.getId());
                throw new IllegalStateException(errorMessage(result.getErrorMessage()));
            }
            siparisService.iyzicoTokeniniKaydet(siparis.getId(), result.getToken());
            return new OdemeFormuBaslat(siparis.getId(), result.getCheckoutFormContent());
        } catch (RuntimeException e) {
            siparisService.odemeyiBasarisizIsaretleBySiparisId(siparis.getId());
            throw new IllegalStateException("Iyzico ödeme formu başlatılamadı. Lütfen tekrar deneyin.", e);
        }
    }

    public OdemeSonucu callbackIsle(String token) {
        kimlikBilgileriniKontrolEt();
        SiparisService.OdemeSiparisOzeti siparis = siparisService.odemeSiparisOzeti(token);
        if (siparis == null || !"Ödeme Bekleniyor".equals(siparis.siparisDurumu())) {
            return OdemeSonucu.HATA;
        }
        RetrieveCheckoutFormRequest request = new RetrieveCheckoutFormRequest();
        request.setLocale(com.iyzipay.model.Locale.TR.getValue());
        request.setConversationId(siparis.siparisId().toString());
        request.setToken(token);
        CheckoutForm result;
        try {
            result = CheckoutForm.retrieve(request, options());
        } catch (RuntimeException e) {
            log.warn("Iyzico ödeme sonucu sorgulanamadı. Sipariş inceleme durumuna alınıyor.");
            siparisService.odemeIncelemedeIsaretle(token, null);
            return OdemeSonucu.INCELEMEDE;
        }
        if (result == null || !Status.SUCCESS.getValue().equalsIgnoreCase(result.getStatus())
                || !result.verifySignature(secretKey)
                || !token.equals(result.getToken())
                || !siparis.siparisId().toString().equals(result.getConversationId())) {
            return OdemeSonucu.HATA;
        }

        if (!("PETSHOP-" + siparis.siparisId()).equals(result.getBasketId())
                || !Currency.TRY.name().equalsIgnoreCase(result.getCurrency())
                || result.getPrice() == null
                || result.getPrice().compareTo(BigDecimal.valueOf(siparis.toplamTutar())
                        .setScale(2, RoundingMode.HALF_UP)) != 0
                || result.getPaidPrice() == null
                || result.getPaidPrice().compareTo(BigDecimal.valueOf(siparis.toplamTutar())
                        .setScale(2, RoundingMode.HALF_UP)) != 0) {
            siparisService.odemeIncelemedeIsaretle(token, result.getPaymentId());
            return OdemeSonucu.INCELEMEDE;
        }

        if (!"SUCCESS".equalsIgnoreCase(result.getPaymentStatus())) {
            siparisService.odemeyiBasarisizIsaretle(token);
            return OdemeSonucu.BASARISIZ;
        }
        Integer fraudStatus = result.getFraudStatus();
        if (fraudStatus == null || fraudStatus == 0
                || (fraudStatus != 1 && fraudStatus != -1)) {
            siparisService.odemeIncelemedeIsaretle(token, result.getPaymentId());
            return OdemeSonucu.INCELEMEDE;
        }
        if (fraudStatus == -1) {
            siparisService.odemeyiBasarisizIsaretle(token);
            return OdemeSonucu.BASARISIZ;
        }
        if (result.getPaymentId() == null || result.getPaymentId().isBlank()) {
            siparisService.odemeIncelemedeIsaretle(token, null);
            return OdemeSonucu.INCELEMEDE;
        }
        boolean onaylandi = siparisService.odemeyiOnayla(token, result.getPaymentId());
        return onaylandi ? OdemeSonucu.BASARILI : OdemeSonucu.BASARISIZ;
    }

    /** IFN bildirimi tek başına güvenilir kabul edilmez. Son fraud sonucu iyzico API'sinden doğrulanır. */
    public boolean fraudBildiriminiIsle(String paymentId, Integer fraudStatus) {
        if (paymentId == null || paymentId.isBlank() || (fraudStatus != 2 && fraudStatus != -1)) {
            return false;
        }
        SiparisService.OdemeSiparisOzeti siparis = siparisService.odemeSiparisOzetiByPaymentId(paymentId);
        if (siparis == null || !"Ödeme İncelemede".equals(siparis.siparisDurumu())) {
            return false;
        }

        RetrievePaymentRequest request = new RetrievePaymentRequest();
        request.setPaymentId(paymentId);
        request.setPaymentConversationId(siparis.siparisId().toString());
        Payment result;
        try {
            result = Payment.retrieve(request, options());
        } catch (RuntimeException e) {
            log.warn("Iyzico fraud sonucu doğrulanamadı. Ödeme incelemede kalacak.");
            throw new IllegalStateException("Iyzico fraud bildirimi doğrulanamadı.", e);
        }

        BigDecimal expected = BigDecimal.valueOf(siparis.toplamTutar()).setScale(2, RoundingMode.HALF_UP);
        if (result == null || !Status.SUCCESS.getValue().equalsIgnoreCase(result.getStatus())
                || !result.verifySignature(secretKey)
                || !paymentId.equals(result.getPaymentId())
                || !siparis.siparisId().toString().equals(result.getConversationId())
                || !("PETSHOP-" + siparis.siparisId()).equals(result.getBasketId())
                || !Currency.TRY.name().equalsIgnoreCase(result.getCurrency())
                || result.getPrice() == null || result.getPrice().compareTo(expected) != 0
                || result.getPaidPrice() == null || result.getPaidPrice().compareTo(expected) != 0
                || !fraudStatus.equals(result.getFraudStatus())) {
            log.warn("Iyzico fraud bildirimi sipariş bilgileriyle eşleşmedi. Ödeme incelemede kalacak.");
            return false;
        }

        if (fraudStatus == 2 && "SUCCESS".equalsIgnoreCase(result.getPaymentStatus())) {
            return siparisService.odemeyiOnayla(siparis.iyzicoToken(), paymentId);
        }
        if (fraudStatus == -1) {
            return siparisService.fraudIncelemesiReddedildi(paymentId);
        }
        return false;
    }

    private Options options() {
        Options options = new Options();
        options.setApiKey(apiKey);
        options.setSecretKey(secretKey);
        options.setBaseUrl(baseUrl);
        return options;
    }

    private Buyer buyer(Kullanici kullanici, OdemeBilgisiFormu form, String ipAdresi) {
        String now = LocalDateTime.now().format(IYZICO_TARIH);
        Buyer buyer = new Buyer();
        buyer.setId(kullanici.getId().toString());
        buyer.setName(form.getAd().trim());
        buyer.setSurname(form.getSoyad().trim());
        buyer.setGsmNumber(telefonuNormalizeEt(form.getTelefon()));
        buyer.setEmail(form.getEposta().trim());
        buyer.setIdentityNumber(form.getKimlikNumarasi().trim());
        buyer.setLastLoginDate(now);
        buyer.setRegistrationAddress(kullanici.getAdres() == null ? form.getAdres().trim() : kullanici.getAdres());
        buyer.setIp(ipAdresi == null || ipAdresi.isBlank() ? "127.0.0.1" : ipAdresi);
        buyer.setCity(form.getIl().trim());
        buyer.setCountry(form.getUlke().trim());
        buyer.setZipCode(form.getPostaKodu().trim());
        return buyer;
    }

    private Address address(OdemeBilgisiFormu form) {
        Address address = new Address();
        address.setContactName(form.getAd().trim() + " " + form.getSoyad().trim());
        address.setCity(form.getIl().trim());
        address.setCountry(form.getUlke().trim());
        address.setAddress(form.getAdres().trim());
        address.setZipCode(form.getPostaKodu().trim());
        return address;
    }

    private String telefonuNormalizeEt(String deger) {
        String telefon = deger.trim().replaceAll("[^0-9+]", "");
        if (telefon.startsWith("+")) return telefon;
        if (telefon.startsWith("0")) return "+90" + telefon.substring(1);
        if (telefon.startsWith("90")) return "+" + telefon;
        return "+90" + telefon;
    }

    private List<BasketItem> basketItems(Long siparisId) {
        List<BasketItem> items = new ArrayList<>();
        siparisService.odemeSepetKalemleriGetir(siparisId).forEach(detay -> {
            BasketItem item = new BasketItem();
            item.setId(detay.urunId().toString());
            item.setName(detay.urunAdi());
            item.setCategory1(detay.kategoriAdi());
            item.setItemType(BasketItemType.PHYSICAL.name());
            item.setPrice(BigDecimal.valueOf(detay.birimFiyat())
                    .multiply(BigDecimal.valueOf(detay.miktar())).setScale(2, RoundingMode.HALF_UP));
            items.add(item);
        });
        return items;
    }

    private void kimlikBilgileriniKontrolEt() {
        if (apiKey.isBlank() || secretKey.isBlank()) {
            throw new IllegalStateException("Iyzico API anahtarları sunucu ayarlarında tanımlı değil.");
        }
    }

    private String errorMessage(String message) {
        return message == null || message.isBlank()
                ? "Iyzico ödeme formu başlatılamadı. Lütfen tekrar deneyin." : message;
    }

    public record OdemeFormuBaslat(Long siparisId, String formIcerigi) {}
    public enum OdemeSonucu { BASARILI, BASARISIZ, INCELEMEDE, HATA }
}
