package com.busra.petshop.service;

import com.busra.petshop.entity.*;
import com.busra.petshop.repository.SiparisRepository;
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

    @Transactional(readOnly = true)
    public List<Siparis> kullaniciSiparisleriniGetir(Long kullaniciId) {
        List<Siparis> siparisler = siparisRepository.findByKullaniciId(kullaniciId);
        siparisler.forEach(s -> s.getSiparisDetaylari().size()); // lazy listeyi transaction içinde yükle
        siparisler.sort(Comparator.comparing(Siparis::getSiparisTarihi, Comparator.nullsLast(Comparator.reverseOrder())));
        return siparisler;
    }
}