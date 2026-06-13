package com.earth;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class EarthquakeService {

    private final EarthquakeRepository earthquakeRepository;
    private final RestTemplate restTemplate;

    // コンストラクタでインジェクション（RestTemplateは都度生成でもOKですが、Bean定義しない場合はここでnewします）
    public EarthquakeService(EarthquakeRepository earthquakeRepository) {
        this.earthquakeRepository = earthquakeRepository;
        this.restTemplate = new RestTemplate();
    }

    public void fetchLatestEarthquakes() {
        // 💡 P2P地震情報の最新10件を取得するURL
        String url = "https://api.p2pquake.net/v2/jma/quake?limit=10";

        try {
            System.out.println("🌐 最新の地震情報をAPIから取得中...");
            
            // APIを叩いて、JSON配列をJavaのList<Map>形式として丸ごと受け取る
            List<Map<String, Object>> response = restTemplate.getForObject(url, List.class);

            if (response == null || response.isEmpty()) {
                System.out.println("⚠️ 取得できる地震データがありませんでした。");
                return;
            }

            int count = 0;
            for (Map<String, Object> quakeData : response) {
                // 1. 地震の基本情報を取得
                Map<String, Object> earthQuakeInfo = (Map<String, Object>) quakeData.get("earthquake");
                if (earthQuakeInfo == null) continue;

                // 2. 発生時刻のパース (例: "2026/06/07 14:15:00")
                String timeStr = (String) earthQuakeInfo.get("time");
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
                LocalDateTime occurrenceTime = LocalDateTime.parse(timeStr, formatter);

                // 3. 震源地とマグニチュードの取得
                Map<String, Object> hypotheticInfo = (Map<String, Object>) earthQuakeInfo.get("hypocenter");
                String epicenter = "不明";
                Double magnitude = -1.0;
                
                if (hypotheticInfo != null) {
                    epicenter = (String) hypotheticInfo.get("name");
                    // マグニチュードが整数(Integer)か浮動小数(Double)か柔軟に処理
                    Object magObj = hypotheticInfo.get("magnitude");
                    if (magObj instanceof Number) {
                        magnitude = ((Number) magObj).doubleValue();
                    }
                }

                // 4. 最大震度の取得 (P2P地震情報では10, 20, 30... というコード値で返るため簡易変換)
                Integer maxScaleCode = (Integer) earthQuakeInfo.get("maxScale");
                int maxIntensity = convertScaleCodeToIntensity(maxScaleCode);
                
             // 重複ブロックチェック (Aの対応)
                if (earthquakeRepository.existsByOccurrenceTimeAndEpicenter(occurrenceTime, epicenter)) {
                    System.out.println("⏩ スキップ: すでに保存済みの地震です (" + epicenter + ")");
                    continue;
                }
                
                // 5. Entityの組み立てと保存
                Earthquake earthquake = new Earthquake();
                earthquake.setOccurrenceTime(occurrenceTime);
                earthquake.setEpicenter(epicenter);
                earthquake.setMagnitude(magnitude);
                earthquake.setMaxIntensity(maxIntensity);
                
                Object pointsObj = quakeData.get("points");
                if (pointsObj != null) {
                    earthquake.setDetailJson(pointsObj.toString());
                }
                

                earthquakeRepository.save(earthquake);
                count++;
            }

            System.out.println("✅ 地震情報の保存が完了したしん！ 件数: " + count);

        } catch (Exception e) {
            System.err.println("❌ 地震データ取得中にエラー発生: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * P2P地震情報の震度コード(maxScale)を、一般的な震度数字(1〜7)に簡易変換するメソッド
     */
    private int convertScaleCodeToIntensity(Integer code) {
        if (code == null) return 0;
        // 10->震度1, 20->震度2, 30->震度3, 40->震度4, 45->震度5弱, 50->震度5強...
        // 今回はシンプルに十の位の数字を「震度」として扱います（5弱/5強、6弱/6強は一律5や6に丸めます）
        return code / 10;
    }
}