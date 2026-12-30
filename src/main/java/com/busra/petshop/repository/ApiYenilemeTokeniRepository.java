package com.busra.petshop.repository;

import com.busra.petshop.entity.ApiYenilemeTokeni;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface ApiYenilemeTokeniRepository extends JpaRepository<ApiYenilemeTokeni, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ApiYenilemeTokeni t join fetch t.kullanici where t.tokenOzeti = :ozet")
    Optional<ApiYenilemeTokeni> ozetIleKilitliGetir(@Param("ozet") String ozet);

    long deleteBySonaErmeZamaniBefore(Instant zaman);

    @Modifying
    @Query("update ApiYenilemeTokeni t set t.iptalEdildi = true where t.kullanici.id = :kullaniciId")
    int kullanicininTokenlariniIptalEt(@Param("kullaniciId") Long kullaniciId);
}
