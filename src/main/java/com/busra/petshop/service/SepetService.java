package com.busra.petshop.service;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.entity.Sepet;
import com.busra.petshop.entity.SepetUrun;
import com.busra.petshop.entity.Urun;
import com.busra.petshop.repository.SepetRepository;
import com.busra.petshop.repository.UrunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class SepetService {

    private final SepetRepository sepetRepository;
    private final UrunRepository urunRepository;

    public SepetService(SepetRepository sepetRepository, UrunRepository urunRepository) {
        this.sepetRepository = sepetRepository;
        this.urunRepository = urunRepository;
    }

    @Transactional
    public Sepet kullaniciSepetiGetirVeYadaOlustur(Kullanici kullanici) {
        return sepetRepository.findByKullaniciId(kullanici.getId())
                .orElseGet(() -> {
                    Sepet yeniSepet = new Sepet();
                    yeniSepet.setKullanici(kullanici);
                    yeniSepet.setToplamTutar(0.0);
                    yeniSepet.setSepetUrunleri(new ArrayList<>());
                    return sepetRepository.save(yeniSepet);
                });
    }

    /** Sepet rozeti için: sepet oluşturmadan toplam adet. */
    @Transactional(readOnly = true)
    public int sepetAdetiGetir(Kullanici kullanici) {
        return sepetRepository.findByKullaniciId(kullanici.getId())
                .map(s -> s.getSepetUrunleri().stream().mapToInt(SepetUrun::getMiktar).sum())
                .orElse(0);
    }

    /** Sepet sayfası için kalemler (liste transaction içinde yüklenir). */
    @Transactional(readOnly = true)
    public List<SepetUrun> sepetKalemleriniGetir(Kullanici kullanici) {
        return sepetRepository.findByKullaniciId(kullanici.getId())
                .map(s -> new ArrayList<>(s.getSepetUrunleri()))
                .orElseGet(ArrayList::new);
    }

    @Transactional
    public Sepet sepeteUrunEkle(Kullanici kullanici, Long urunId, int miktar) {
        if (miktar <= 0) {
            throw new IllegalArgumentException("Miktar en az 1 olmalıdır.");
        }
        Urun urun = urunRepository.findById(urunId)
                .orElseThrow(() -> new IllegalArgumentException("Ürün bulunamadı: " + urunId));

        Sepet sepet = kullaniciSepetiGetirVeYadaOlustur(kullanici);
        SepetUrun mevcut = kalemBul(sepet, urunId);

        int yeniMiktar = (mevcut != null ? mevcut.getMiktar() : 0) + miktar;
        stokKontrol(urun, yeniMiktar);

        if (mevcut != null) {
            mevcut.setMiktar(yeniMiktar);
        } else {
            SepetUrun yeniSepetUrun = new SepetUrun();
            yeniSepetUrun.setSepet(sepet);
            yeniSepetUrun.setUrun(urun);
            yeniSepetUrun.setMiktar(miktar);
            sepet.getSepetUrunleri().add(yeniSepetUrun);
        }

        toplamiHesapla(sepet);
        return sepetRepository.save(sepet);
    }

    /** Sepetteki bir ürünün miktarını belirler. Miktar 0 veya altıysa ürün sepetten çıkarılır. */
    @Transactional
    public Sepet urunMiktariniGuncelle(Kullanici kullanici, Long urunId, int miktar) {
        Sepet sepet = kullaniciSepetiGetirVeYadaOlustur(kullanici);
        SepetUrun kalem = kalemBul(sepet, urunId);
        if (kalem == null) {
            throw new IllegalArgumentException("Bu ürün sepetinizde değil.");
        }

        if (miktar <= 0) {
            sepet.getSepetUrunleri().remove(kalem); // orphanRemoval: satır veritabanından da silinir
        } else {
            stokKontrol(kalem.getUrun(), miktar);
            kalem.setMiktar(miktar);
        }

        toplamiHesapla(sepet);
        return sepetRepository.save(sepet);
    }

    @Transactional
    public Sepet urunuSepettenCikar(Kullanici kullanici, Long urunId) {
        return urunMiktariniGuncelle(kullanici, urunId, 0);
    }

    private SepetUrun kalemBul(Sepet sepet, Long urunId) {
        for (SepetUrun kalem : sepet.getSepetUrunleri()) {
            if (kalem.getUrun().getId().equals(urunId)) {
                return kalem;
            }
        }
        return null;
    }

    private void stokKontrol(Urun urun, int istenenMiktar) {
        if (istenenMiktar > urun.getStokMiktari()) {
            throw new IllegalArgumentException(
                    "Yetersiz stok. \"" + urun.getUrunAdi() + "\" için mevcut stok: " + urun.getStokMiktari());
        }
    }

    private void toplamiHesapla(Sepet sepet) {
        double toplam = 0.0;
        for (SepetUrun kalem : sepet.getSepetUrunleri()) {
            toplam += kalem.getUrun().getFiyat() * kalem.getMiktar();
        }
        sepet.setToplamTutar(toplam);
    }
}