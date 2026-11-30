package com.busra.petshop.controller;

import com.busra.petshop.entity.Urun;
import com.busra.petshop.service.UrunService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// @CrossOrigin(origins = "*") KALDIRILDI: arayüz aynı sunucudan (Thymeleaf) servis ediliyor, CORS gerekmiyor.
@RestController
@RequestMapping("/api/urunler")
public class UrunController {

    private final UrunService urunService;

    public UrunController(UrunService urunService) {
        this.urunService = urunService;
    }

    @GetMapping
    public ResponseEntity<List<Urun>> tumUrunleriGetir() {
        return ResponseEntity.ok(urunService.tumUrunleriGetir());
    }

    @GetMapping("/kategori/{kategoriId}")
    public ResponseEntity<List<Urun>> kategoriyeGoreGetir(@PathVariable Long kategoriId) {
        return ResponseEntity.ok(urunService.kategoriyeGoreGetir(kategoriId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Urun> idIleGetir(@PathVariable Long id) {
        Urun urun = urunService.idIleGetir(id);
        if (urun == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(urun);
    }

    @PostMapping
    public ResponseEntity<?> ekle(@RequestBody Urun urun) {
        String hata = dogrula(urun);
        if (hata != null) {
            return ResponseEntity.badRequest().body(Map.of("hata", hata));
        }
        urun.setId(null); // yeni kayıt: var olan bir ürünün üzerine yazılmasın
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(urunService.kaydet(urun));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("hata", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> guncelle(@PathVariable Long id, @RequestBody Urun urun) {
        if (urunService.idIleGetir(id) == null) {
            return ResponseEntity.notFound().build();
        }
        String hata = dogrula(urun);
        if (hata != null) {
            return ResponseEntity.badRequest().body(Map.of("hata", hata));
        }
        urun.setId(id);
        try {
            return ResponseEntity.ok(urunService.kaydet(urun));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("hata", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> sil(@PathVariable Long id) {
        try {
            urunService.sil(id);
            return ResponseEntity.noContent().build();
        } catch (DataIntegrityViolationException e) {
            // Ürün bir sepette veya geçmiş siparişte kullanılıyor
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("hata", "Bu ürün sepet/sipariş kayıtlarında kullanıldığı için silinemez."));
        }
    }

    private String dogrula(Urun urun) {
        if (urun.getUrunAdi() == null || urun.getUrunAdi().isBlank()) {
            return "Ürün adı zorunludur.";
        }
        if (urun.getFiyat() <= 0) {
            return "Fiyat 0'dan büyük olmalıdır.";
        }
        if (urun.getStokMiktari() < 0) {
            return "Stok miktarı negatif olamaz.";
        }
        if (urun.getKategori() == null || urun.getKategori().getId() == null) {
            return "Kategori zorunludur (kategori.id).";
        }
        return null;
    }
}