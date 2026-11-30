package com.busra.petshop.controller;

import com.busra.petshop.entity.Kategori;
import com.busra.petshop.service.KategoriService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kategoriler")
public class KategoriController {

    private final KategoriService kategoriService;

    public KategoriController(KategoriService kategoriService) {
        this.kategoriService = kategoriService;
    }

    @GetMapping
    public ResponseEntity<List<Kategori>> tumKategorileriGetir() {
        return ResponseEntity.ok(kategoriService.tumKategorileriGetir());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Kategori> idIleGetir(@PathVariable Long id) {
        Kategori kategori = kategoriService.idIleGetir(id);
        if (kategori == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(kategori);
    }

    @PostMapping
    public ResponseEntity<?> ekle(@RequestBody Kategori kategori) {
        if (kategori.getKategoriAdi() == null || kategori.getKategoriAdi().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("hata", "Kategori adı zorunludur."));
        }
        kategori.setId(null);
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(kategoriService.kaydet(kategori));
        } catch (DataIntegrityViolationException e) { // kategoriAdi unique
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("hata", "Bu isimde bir kategori zaten var."));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> sil(@PathVariable Long id) {
        try {
            kategoriService.sil(id);
            return ResponseEntity.noContent().build();
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("hata", "Bu kategoriye bağlı ürünler var; önce onları silin veya taşıyın."));
        }
    }
}