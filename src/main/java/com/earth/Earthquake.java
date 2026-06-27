package com.earth;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import lombok.Data;

@Entity
@Data // 💡 これを付けるだけで、ゲッター・セッター・toStringなどをLombokが自動生成してくれます！
public class Earthquake {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime occurrenceTime; // 発生時刻
    private String epicenter;            // 震源地
    private Double magnitude;            // マグニチュード (例: 4.5)
    private Integer maxIntensity;   // 最大震度 (数字で管理、例: 3, 4, 5... P2P地震情報の仕様に合わせます)
 // (既存のフィールドの下に追加)
    @Column(columnDefinition = "TEXT") // 💡 H2やMySQL等で数百万文字まで入るデータ型に指定します
    private String detailJson;
}