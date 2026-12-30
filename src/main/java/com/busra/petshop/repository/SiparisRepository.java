package com.busra.petshop.repository;

import com.busra.petshop.entity.Siparis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Repository
public interface SiparisRepository extends JpaRepository<Siparis, Long> {
    List<Siparis> findByKullaniciId(Long kullaniciId);

    Optional<Siparis> findByIyzicoToken(String iyzicoToken);

    Optional<Siparis> findByIyzicoPaymentId(String iyzicoPaymentId);

    List<Siparis> findBySiparisDurumuAndSiparisTarihiBefore(String siparisDurumu, LocalDateTime sonTarih);
}
