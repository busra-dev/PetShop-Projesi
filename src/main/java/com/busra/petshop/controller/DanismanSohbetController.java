package com.busra.petshop.controller;

import com.busra.petshop.dto.AiDanismanYanit;
import com.busra.petshop.dto.AiSoruIstek;
import com.busra.petshop.entity.DanismanSohbet;
import com.busra.petshop.entity.Urun;
import com.busra.petshop.repository.UrunRepository;
import com.busra.petshop.service.DanismanSohbetService;
import com.busra.petshop.service.KullaniciService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.security.Principal;
import java.util.List;
import java.util.Map;

// @CrossOrigin(origins = "*") KALDIRILDI: arayüz aynı sunucudan servis ediliyor.
@RestController
@RequestMapping("/api/danisman")
public class DanismanSohbetController {

    private static final Logger log = LoggerFactory.getLogger(DanismanSohbetController.class);
    private static final String HATA_MESAJI =
            "Şu anda yapay zeka danışman servisine ulaşılamıyor. Lütfen daha sonra tekrar deneyin.";

    private final UrunRepository urunRepository;
    private final DanismanSohbetService sohbetService;
    private final KullaniciService kullaniciService;
    private final RestTemplate restTemplate;
    private final String pythonAiUrl;

    public DanismanSohbetController(UrunRepository urunRepository,
                                    DanismanSohbetService sohbetService,
                                    KullaniciService kullaniciService,
                                    // application.properties: ai.service.url=http://localhost:5000/predict
                                    @Value("${ai.service.url:http://localhost:5000/predict}") String pythonAiUrl) {
        this.urunRepository = urunRepository;
        this.sohbetService = sohbetService;
        this.kullaniciService = kullaniciService;
        this.pythonAiUrl = pythonAiUrl;

        // Zaman aşımı olmadan Python servisi takılırsa Tomcat thread'i sonsuza kadar bekler
        SimpleClientHttpRequestFactory fabrika = new SimpleClientHttpRequestFactory();
        fabrika.setConnectTimeout(2000);
        fabrika.setReadTimeout(5000);
        this.restTemplate = new RestTemplate(fabrika);
    }

    @PostMapping("/sor")
    public ResponseEntity<AiDanismanYanit> danismanaSor(@RequestBody AiSoruIstek istek, Principal principal) {
        String mesaj = (istek == null || istek.getMesaj() == null) ? "" : istek.getMesaj().trim();
        if (mesaj.isEmpty()) {
            AiDanismanYanit bos = new AiDanismanYanit();
            bos.setCevap("Lütfen bir mesaj yazın.");
            return ResponseEntity.badRequest().body(bos);
        }
        if (mesaj.length() > 1000) { // DanismanSohbet.kullaniciMesaji sütun sınırı
            mesaj = mesaj.substring(0, 1000);
        }

        AiDanismanYanit yanit;
        try {
            yanit = pythonaSor(mesaj);
        } catch (RuntimeException e) {
            // Python servisi kapalı / yavaş / bozuk yanıt: sebebi logla, kullanıcıya düzgün hata dön
            log.warn("AI servisine ulaşılamadı ({}): {}", pythonAiUrl, e.toString());
            AiDanismanYanit hataYanit = new AiDanismanYanit();
            hataYanit.setCevap(HATA_MESAJI);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(hataYanit);
        }

        sohbetiKaydet(principal, mesaj, yanit);
        return ResponseEntity.ok(yanit);
    }

    private AiDanismanYanit pythonaSor(String mesaj) {
        Map<?, ?> pythonYaniti = restTemplate.postForObject(pythonAiUrl, Map.of("mesaj", mesaj), Map.class);
        if (pythonYaniti == null) {
            throw new IllegalStateException("AI servisi boş yanıt döndürdü");
        }

        AiDanismanYanit yanit = new AiDanismanYanit();
        yanit.setTag(metin(pythonYaniti.get("tag")));
        yanit.setCevap(metin(pythonYaniti.get("cevap")));
        yanit.setUrunEtiketi(metin(pythonYaniti.get("urun_etiketi")));
        if (pythonYaniti.get("confidence") instanceof Number sayi) {
            yanit.setConfidence(sayi.doubleValue());
        }
        if (yanit.getCevap() == null || yanit.getCevap().isBlank()) {
            throw new IllegalStateException("AI servisi 'cevap' alanını döndürmedi");
        }

        // Python bir ürün etiketi döndürdüyse veritabanından eşleşen ürünü bul
        String urunEtiketi = yanit.getUrunEtiketi();
        if (urunEtiketi != null && !urunEtiketi.isBlank()) {
            String aramaKelimesi = urunEtiketi.replace("_", " ");
            List<Urun> eslesenler = urunRepository
                    .findByUrunAdiContainingIgnoreCaseOrAciklamaContainingIgnoreCase(aramaKelimesi, aramaKelimesi);

            // Stokta olan ilk ürünü tercih et; hiçbiri stokta değilse ilk eşleşmeyi ver
            eslesenler.stream().filter(u -> u.getStokMiktari() > 0).findFirst()
                    .or(() -> eslesenler.stream().findFirst())
                    .ifPresent(yanit::setOnerilenUrun);
        }
        return yanit;
    }

    /** Sohbet geçmişi: giriş yapmamış kullanıcılarda kullanici alanı boş kalır. Kayıt hatası yanıtı bozmaz. */
    private void sohbetiKaydet(Principal principal, String mesaj, AiDanismanYanit yanit) {
        try {
            DanismanSohbet sohbet = new DanismanSohbet();
            sohbet.setKullaniciMesaji(mesaj);
            String cevap = yanit.getCevap();
            sohbet.setAiCevabi(cevap.length() > 2000 ? cevap.substring(0, 2000) : cevap);
            sohbet.setOnerilenUrun(yanit.getOnerilenUrun());
            if (principal != null) {
                sohbet.setKullanici(kullaniciService.epostaIleGetir(principal.getName()));
            }
            sohbetService.sohbetKaydet(sohbet);
        } catch (RuntimeException e) {
            log.warn("Sohbet kaydedilemedi: {}", e.getMessage());
        }
    }

    private static String metin(Object nesne) {
        return nesne == null ? null : nesne.toString();
    }
}