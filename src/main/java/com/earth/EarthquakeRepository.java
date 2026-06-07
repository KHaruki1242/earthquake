package com.earth;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EarthquakeRepository extends JpaRepository<Earthquake, Long> {
    // 基本的な保存(save)や全件取得(findAll)はこれだけで使えます！
}