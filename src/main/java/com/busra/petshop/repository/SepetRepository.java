package com.busra.petshop.repository;

import com.busra.petshop.entity.Sepet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface SepetRepository extends JpaRepository<Sepet, Long> {
    Optional<Sepet> findByKullaniciId(Long kullaniciId);
}