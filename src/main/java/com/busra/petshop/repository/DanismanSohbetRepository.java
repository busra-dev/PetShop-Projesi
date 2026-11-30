package com.busra.petshop.repository;

import com.busra.petshop.entity.DanismanSohbet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DanismanSohbetRepository extends JpaRepository<DanismanSohbet, Long> {
    List<DanismanSohbet> findByKullaniciId(Long kullaniciId);
}