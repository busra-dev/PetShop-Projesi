package com.busra.petshop.service;

import com.busra.petshop.dto.VitrinBolumu;
import com.busra.petshop.entity.Kategori;
import com.busra.petshop.entity.Urun;
import com.busra.petshop.repository.KategoriRepository;
import com.busra.petshop.repository.UrunRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

@Service
public class UrunService {

    private final UrunRepository urunRepository;
    private final KategoriRepository kategoriRepository;

    public UrunService(UrunRepository urunRepository, KategoriRepository kategoriRepository) {
        this.urunRepository = urunRepository;
        this.kategoriRepository = kategoriRepository;
    }

    public List<Urun> tumUrunleriGetir() {
        return urunRepository.findAll();
    }

    public List<Urun> kategoriyeGoreGetir(Long kategoriId) {
        return urunRepository.findByKategoriId(kategoriId);
    }

    public Urun idIleGetir(Long id) {
        return urunRepository.findById(id).orElse(null);
    }

    /** Ürün detay sayfası: kategori adı da şablonda kullanıldığı için lazy kategori burada yüklenir. */
    @Transactional(readOnly = true)
    public Urun detayGetir(Long id) {
        Urun urun = urunRepository.findById(id).orElse(null);
        if (urun != null && urun.getKategori() != null) {
            urun.getKategori().getKategoriAdi();
        }
        return urun;
    }

    /** Bir kategorinin doğrudan alt kategorileri (menü sırasına göre). Kategori sayfasındaki alt kategori seçimi için. */
    public List<Kategori> altKategorileriGetir(Long ustKategoriId) {
        return kategoriRepository.findByUstKategoriId(ustKategoriId).stream()
                .sorted(Comparator.comparingInt(Kategori::getMenuSirasi).thenComparing(Kategori::getId))
                .toList();
    }

    public Kategori kategoriGetir(Long id) {
        return kategoriRepository.findById(id).orElse(null);
    }

    /** Bir kategorinin ve tüm alt kategorilerinin ürünleri ("Kedi" seçilince "Kedi Mamaları" ürünleri de gelir). */
    @Transactional(readOnly = true)
    public List<Urun> kategoriAgacindanGetir(Long kategoriId) {
        List<Urun> sonuc = new ArrayList<>();
        for (Long id : kategoriAgacIdleri(kategoriId)) {
            sonuc.addAll(urunRepository.findByKategoriId(id));
        }
        return sonuc;
    }

    /**
     * Ana sayfa vitrini: tüm ürünleri değil, en fazla "toplamLimit" ürünü gösterir.
     * Ana kategorilerden (Kedi, Köpek, Kuş...) eşit sayıda ve en yeni ürünlerden seçilir, sırayla karıştırılır
     * (kedi, köpek, kuş, kedi, köpek, kuş...). Bir kategoride ürün azsa kalan yer diğerlerinden doldurulur.
     */
    @Transactional(readOnly = true)
    public List<Urun> anaSayfaUrunleri(int toplamLimit) {
        Pageable enYeniler = PageRequest.of(0, toplamLimit, Sort.by(Sort.Direction.DESC, "id"));

        List<Kategori> anaKategoriler = kategoriRepository.findByUstKategoriIsNullOrderByMenuSirasiAscIdAsc();
        if (anaKategoriler.isEmpty()) {
            return urunRepository.findAll(enYeniler).getContent();
        }

        List<List<Urun>> gruplar = new ArrayList<>();
        for (Kategori ana : anaKategoriler) {
            gruplar.add(urunRepository.findByKategoriIdIn(kategoriAgacIdleri(ana.getId()), enYeniler));
        }

        List<Urun> sonuc = new ArrayList<>();
        for (int sira = 0; sonuc.size() < toplamLimit; sira++) {
            boolean eklendi = false;
            for (List<Urun> grup : gruplar) {
                if (sira < grup.size() && sonuc.size() < toplamLimit) {
                    sonuc.add(grup.get(sira));
                    eklendi = true;
                }
            }
            if (!eklendi) {
                break;
            }
        }
        return sonuc;
    }

    /**
     * Ana sayfa vitrini: her ana kategori (Kedi, Köpek, Kuş...) için ayrı bir satır; satırda o kategorinin ve
     * alt kategorilerinin en yeni "kategoriBasinaLimit" ürünü bulunur. Satır sırası menü sırasını izler
     * (kategorilerdeki menu_sirasi, eşitse id). Ürünü olmayan kategori gösterilmez.
     */
    @Transactional(readOnly = true)
    public List<VitrinBolumu> anaSayfaVitrini(int kategoriBasinaLimit) {
        Pageable enYeniler = PageRequest.of(0, kategoriBasinaLimit, Sort.by(Sort.Direction.DESC, "id"));
        List<VitrinBolumu> bolumler = new ArrayList<>();
        for (Kategori ana : kategoriRepository.findByUstKategoriIsNullOrderByMenuSirasiAscIdAsc()) {
            List<Urun> urunler = urunRepository.findByKategoriIdIn(kategoriAgacIdleri(ana.getId()), enYeniler);
            if (!urunler.isEmpty()) {
                bolumler.add(new VitrinBolumu(ana.getId(), ana.getKategoriAdi(), urunler));
            }
        }
        return bolumler;
    }

    /** Verilen kategorinin ve tüm alt kategorilerinin id'leri. */
    private List<Long> kategoriAgacIdleri(Long kategoriId) {
        List<Long> idler = new ArrayList<>();
        Deque<Long> kuyruk = new ArrayDeque<>();
        kuyruk.add(kategoriId);
        while (!kuyruk.isEmpty()) {
            Long id = kuyruk.poll();
            if (idler.contains(id)) {
                continue; // döngüye karşı koruma
            }
            idler.add(id);
            for (Kategori alt : kategoriRepository.findByUstKategoriId(id)) {
                kuyruk.add(alt.getId());
            }
        }
        return idler;
    }

    /** Arama kutusu: ürün adı veya açıklamasında geçenler. */
    public List<Urun> ara(String anahtar) {
        return urunRepository.findByUrunAdiContainingIgnoreCaseOrAciklamaContainingIgnoreCase(anahtar, anahtar);
    }

    /**
     * /urunler?kategori=kopek gibi sade yazılmış (küçük harf, Türkçe karaktersiz) kategori adını,
     * adı bunu içeren kategorilerle eşleştirir ("Köpek" ve "Köpek Maması" kategorileri ikisi de gelir).
     * Eşleşen kategori yoksa ürün adı/açıklamasında arama yapar.
     */
    @Transactional(readOnly = true)
    public List<Urun> kategoriSlugIleGetir(String slug) {
        String hedef = sadelestir(slug);
        List<Urun> sonuc = new ArrayList<>();
        if (!hedef.isEmpty()) {
            for (Kategori kategori : kategoriRepository.findAll()) {
                if (sadelestir(kategori.getKategoriAdi()).contains(hedef)) {
                    sonuc.addAll(urunRepository.findByKategoriId(kategori.getId()));
                }
            }
        }
        return sonuc.isEmpty() ? ara(slug) : sonuc;
    }

    public Urun kaydet(Urun urun) {
        Long kategoriId = urun.getKategori() != null ? urun.getKategori().getId() : null;
        Kategori kategori = kategoriId == null ? null : kategoriRepository.findById(kategoriId).orElse(null);
        if (kategori == null) {
            throw new IllegalArgumentException("Geçerli bir kategori seçilmelidir.");
        }
        urun.setKategori(kategori);
        return urunRepository.save(urun);
    }

    public void sil(Long id) {
        urunRepository.deleteById(id);
    }

    private static String sadelestir(String metin) {
        if (metin == null) {
            return "";
        }
        return metin.trim().toLowerCase(Locale.forLanguageTag("tr-TR"))
                .replace('ı', 'i').replace('ö', 'o').replace('ü', 'u')
                .replace('ş', 's').replace('ç', 'c').replace('ğ', 'g');
    }
}