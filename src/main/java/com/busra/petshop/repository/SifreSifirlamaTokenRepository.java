package com.busra.petshop.repository;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.entity.SifreSifirlamaToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SifreSifirlamaTokenRepository extends JpaRepository<SifreSifirlamaToken, Long> {

    Optional<SifreSifirlamaToken> findByTokenOzeti(String tokenOzeti);

    // Türetilmiş silme: çağıran metodun @Transactional olması gerekir
    void deleteByKullanici(Kullanici kullanici);
}