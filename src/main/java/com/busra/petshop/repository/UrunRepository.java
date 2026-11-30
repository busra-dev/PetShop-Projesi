package com.busra.petshop.repository;

import com.busra.petshop.entity.Urun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Pageable;
import java.util.Collection;
import java.util.List;

@Repository
public interface UrunRepository extends JpaRepository<Urun, Long> {
    // Kategoriye göre ürünleri getirmek için özel metod
    List<Urun> findByKategoriId(Long kategoriId);
    // Birden fazla kategorideki ürünler, sayfalı/sınırlı (ana sayfa vitrini için)
    List<Urun> findByKategoriIdIn(Collection<Long> kategoriIdleri, Pageable sayfa);
    List<Urun> findByUrunAdiContainingIgnoreCaseOrAciklamaContainingIgnoreCase(String urunAdi, String aciklama);
}