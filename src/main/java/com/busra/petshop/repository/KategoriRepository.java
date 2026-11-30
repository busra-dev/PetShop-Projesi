package com.busra.petshop.repository;

import com.busra.petshop.entity.Kategori;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface KategoriRepository extends JpaRepository<Kategori, Long> {
    // Bir kategorinin doğrudan alt kategorileri
    List<Kategori> findByUstKategoriId(Long ustKategoriId);

    // Ana kategoriler (üst kategorisi olmayanlar), menü sırasına göre
    List<Kategori> findByUstKategoriIsNullOrderByMenuSirasiAscIdAsc();
}