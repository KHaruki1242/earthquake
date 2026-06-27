package com.earth;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EarthquakeRepository extends JpaRepository<Earthquake, Long> {
    
    // 既存の重複チェック用
    boolean existsByOccurrenceTimeAndEpicenter(LocalDateTime occurrenceTime, String epicenter);
    
    // 既存の全件最新順用
    List<Earthquake> findAllByOrderByOccurrenceTimeDesc();

    // 💡 修正完了：戻り値を Page にし、Pageable を受け取るメソッド1つに絞りました！
    Page<Earthquake> findByOccurrenceTimeBetweenOrderByOccurrenceTimeDesc(LocalDateTime start, LocalDateTime end, Pageable pageable);
}