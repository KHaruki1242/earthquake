package com.earth;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EarthquakeRepository extends JpaRepository<Earthquake, Long> {
    
    // 💡 発生時刻の新しい順（降順）で全件取得する魔法のメソッド（Bの対応）
    List<Earthquake> findAllByOrderByOccurrenceTimeDesc();

    // 💡 重複チェック用：同じ時間・同じ震源地のデータがすでにあるか探す（Aの対応）
    boolean existsByOccurrenceTimeAndEpicenter(LocalDateTime occurrenceTime, String epicenter);
}