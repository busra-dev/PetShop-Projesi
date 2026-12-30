package com.busra.petshop.service;

import com.busra.petshop.entity.*;
import com.busra.petshop.repository.SiparisRepository;
import com.busra.petshop.dto.OdemeBilgisiFormu;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class SiparisService {

    private final SiparisRepository siparisRepository;
    private final SepetService sepetService;

    public SiparisService(SiparisRepository siparisRepository, SepetService sepetService) {
        this.siparisRepository = siparisRepository;
        this.sepetService = sepetService;
    }

    /**
     * Sepeti siparişe çevirir. Tek bir transaction içinde: stok kontrolü + stok düşme +
     * sipariş kaydı + sepeti boşaltma birlikte başarılı olur ya da birlikte geri alınır.
     * @return sipariş; sepet boşsa null
     * @throws IllegalStateException stok yetersizse
     */
    @Transactional
    public Siparis sepetiSiparisYap(Kullanici kullanici) {
        Sepet sepet = sepetService.kullaniciSepetiGetirVeYadaOlustur(kullanici);

        if (sepet.getSepetUrunleri().isEmpty()) {
            return null;
        }

        Siparis siparis = new Siparis();
        siparis.setKullanici(kullanici);
        siparis.setSiparisTarihi(LocalDateTime.now());
        siparis.setSiparisDurumu("Hazırlanıyor");

        List<SiparisDetay> detaylar = new ArrayList<>();
        double toplam = 0.0;
        for (SepetUrun su : sepet.getSepetUrunleri()) {
            Urun urun = su.getUrun();
            if (urun.getStokMiktari() < su.getMiktar()) {
                throw new IllegalStateException(
                        "Yetersiz stok: " + urun.getUrunAdi() + " (mevcut: " + urun.getStokMiktari() + ")");
            }
            // Managed entity: transaction sonunda otomatik güncellenir
            urun.setStokMiktari(urun.getStokMiktari() - su.getMiktar());

            SiparisDetay detay = new SiparisDetay();
            detay.setSiparis(siparis);
            detay.setUrun(urun);
            detay.setMiktar(su.getMiktar());
            detay.setBirimFiyat(urun.getFiyat());   // sipariş anındaki fiyat saklanır
            detaylar.add(detay);

            toplam += urun.getFiyat() * su.getMiktar();   // güncel fiyattan yeniden hesapla
        }

        siparis.setSiparisDetaylari(detaylar);
        siparis.setToplamTutar(toplam);

        // Sepeti boşalt (orphanRemoval sayesinde SepetUrun satırları silinir)
        sepet.getSepetUrunleri().clear();
        sepet.setToplamTutar(0.0);

        return siparisRepository.save(siparis);
    }

    /** Web ödeme akışı için sipariş görüntüsünü kaydeder ve ödeme bitene kadar stoğu ayırır. */
    @Transactional
    public Siparis odemeIcinSiparisOlustur(Kullanici kullanici, OdemeBilgisiFormu form) {
        Sepet sepet = sepetService.kullaniciSepetiGetirVeYadaOlustur(kullanici);
        if (sepet.getSepetUrunleri().isEmpty()) {
            return null;
        }

        Siparis siparis = new Siparis();
        siparis.setKullanici(kullanici);
        siparis.setSiparisTarihi(LocalDateTime.now());
        siparis.setSiparisDurumu("Ödeme Bekleniyor");
        siparis.setTeslimatAdresi(form.getAdres().trim() + ", " + form.getIl().trim() + ", "
                + form.getPostaKodu().trim() + ", " + form.getUlke().trim());

        List<SiparisDetay> detaylar = new ArrayList<>();
        double toplam = 0.0;
        for (SepetUrun kalem : sepet.getSepetUrunleri()) {
            Urun urun = kalem.getUrun();
            if (urun.getStokMiktari() < kalem.getMiktar()) {
                throw new IllegalStateException("Yetersiz stok: " + urun.getUrunAdi()
                        + " (mevcut: " + urun.getStokMiktari() + ")");
            }
            urun.setStokMiktari(urun.getStokMiktari() - kalem.getMiktar());
            SiparisDetay detay = new SiparisDetay();
            detay.setSiparis(siparis);
            detay.setUrun(urun);
            detay.setMiktar(kalem.getMiktar());
            detay.setBirimFiyat(urun.getFiyat());
            detaylar.add(detay);
            toplam += urun.getFiyat() * kalem.getMiktar();
        }
        siparis.setSiparisDetaylari(detaylar);
        siparis.setToplamTutar(toplam);
        return siparisRepository.save(siparis);
    }

    @Transactional
    public void iyzicoTokeniniKaydet(Long siparisId, String token) {
        Siparis siparis = siparisRepository.findById(siparisId)
                .orElseThrow(() -> new IllegalArgumentException("Sipariş bulunamadı."));
        if (!"Ödeme Bekleniyor".equals(siparis.getSiparisDurumu())) {
            throw new IllegalStateException("Sipariş ödeme beklemiyor.");
        }
        siparis.setIyzicoToken(token);
    }

    @Transactional(readOnly = true)
    public Long siparisIdTokenIle(String token) {
        return siparisRepository.findByIyzicoToken(token).map(Siparis::getId).orElse(null);
    }

    @Transactional(readOnly = true)
    public OdemeSiparisOzeti odemeSiparisOzeti(String token) {
        return siparisRepository.findByIyzicoToken(token)
                .map(s -> new OdemeSiparisOzeti(s.getId(), s.getToplamTutar(), s.getSiparisDurumu(),
                        s.getIyzicoToken()))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public OdemeSiparisOzeti odemeSiparisOzetiByPaymentId(String paymentId) {
        return siparisRepository.findByIyzicoPaymentId(paymentId)
                .map(s -> new OdemeSiparisOzeti(s.getId(), s.getToplamTutar(), s.getSiparisDurumu(),
                        s.getIyzicoToken()))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<OdemeSepetKalemi> odemeSepetKalemleriGetir(Long siparisId) {
        Siparis siparis = siparisRepository.findById(siparisId)
                .orElseThrow(() -> new IllegalArgumentException("Sipariş bulunamadı."));
        return siparis.getSiparisDetaylari().stream()
                .map(detay -> new OdemeSepetKalemi(detay.getUrun().getId(), detay.getUrun().getUrunAdi(),
                        detay.getUrun().getKategori().getKategoriAdi(), detay.getBirimFiyat(), detay.getMiktar()))
                .toList();
    }

    @Transactional
    public boolean odemeyiOnayla(String token, String paymentId) {
        Siparis siparis = siparisRepository.findByIyzicoToken(token).orElse(null);
        if (!odemeSonuclanmayiBekliyor(siparis)) {
            return false;
        }
        siparis.setIyzicoPaymentId(paymentId);
        siparis.setSiparisDurumu("Hazırlanıyor");
        List<SepetUrun> sepettekiler = sepetService.sepetKalemleriniGetir(siparis.getKullanici());
        for (SiparisDetay detay : siparis.getSiparisDetaylari()) {
            sepettekiler.stream()
                    .filter(k -> k.getUrun().getId().equals(detay.getUrun().getId()))
                    .findFirst()
                    .ifPresent(k -> sepetService.urunMiktariniGuncelle(siparis.getKullanici(),
                            detay.getUrun().getId(), k.getMiktar() - detay.getMiktar()));
        }
        return true;
    }

    @Transactional
    public void odemeyiBasarisizIsaretle(String token) {
        Siparis siparis = siparisRepository.findByIyzicoToken(token).orElse(null);
        odemeyiBasarisizIsaretle(siparis, "Ödeme Başarısız");
    }

    @Transactional
    public void odemeyiBasarisizIsaretleBySiparisId(Long siparisId) {
        Siparis siparis = siparisRepository.findById(siparisId).orElse(null);
        odemeyiBasarisizIsaretle(siparis, "Ödeme Başarısız");
    }

    @Transactional
    public boolean fraudIncelemesiReddedildi(String paymentId) {
        Siparis siparis = siparisRepository.findByIyzicoPaymentId(paymentId).orElse(null);
        if (!odemeSonuclanmayiBekliyor(siparis)) {
            return false;
        }
        odemeyiBasarisizIsaretle(siparis, "Ödeme Başarısız");
        return true;
    }

    @Transactional
    public void odemeIncelemedeIsaretle(String token, String paymentId) {
        Siparis siparis = siparisRepository.findByIyzicoToken(token).orElse(null);
        if (siparis != null && "Ödeme Bekleniyor".equals(siparis.getSiparisDurumu())) {
            siparis.setIyzicoPaymentId(paymentId);
            siparis.setSiparisDurumu("Ödeme İncelemede");
        }
    }

    @Transactional
    public void suresiDolanOdemeleriIptalEt() {
        LocalDateTime esik = LocalDateTime.now().minusMinutes(30);
        siparisRepository.findBySiparisDurumuAndSiparisTarihiBefore("Ödeme Bekleniyor", esik)
                .forEach(siparis -> {
                    stoklariGeriYukle(siparis);
                    siparis.setSiparisDurumu("Ödeme Süresi Doldu");
                });
    }

    private void stoklariGeriYukle(Siparis siparis) {
        for (SiparisDetay detay : siparis.getSiparisDetaylari()) {
            Urun urun = detay.getUrun();
            urun.setStokMiktari(urun.getStokMiktari() + detay.getMiktar());
        }
    }

    private void odemeyiBasarisizIsaretle(Siparis siparis, String durum) {
        if (!odemeSonuclanmayiBekliyor(siparis)) {
            return;
        }
        stoklariGeriYukle(siparis);
        siparis.setSiparisDurumu(durum);
    }

    private boolean odemeSonuclanmayiBekliyor(Siparis siparis) {
        return siparis != null && ("Ödeme Bekleniyor".equals(siparis.getSiparisDurumu())
                || "Ödeme İncelemede".equals(siparis.getSiparisDurumu()));
    }

    public record OdemeSepetKalemi(Long urunId, String urunAdi, String kategoriAdi,
                                   double birimFiyat, int miktar) {}
    public record OdemeSiparisOzeti(Long siparisId, double toplamTutar, String siparisDurumu,
                                    String iyzicoToken) {}

    @Transactional(readOnly = true)
    public List<Siparis> kullaniciSiparisleriniGetir(Long kullaniciId) {
        List<Siparis> siparisler = siparisRepository.findByKullaniciId(kullaniciId);
        siparisler.forEach(s -> s.getSiparisDetaylari().size()); // lazy listeyi transaction içinde yükle
        siparisler.sort(Comparator.comparing(Siparis::getSiparisTarihi, Comparator.nullsLast(Comparator.reverseOrder())));
        return siparisler;
    }
}
