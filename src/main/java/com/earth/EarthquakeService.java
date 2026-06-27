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

    // コンストラクタでインジェクション
    public EarthquakeService(EarthquakeRepository earthquakeRepository) {
        this.earthquakeRepository = earthquakeRepository;
        this.restTemplate = new RestTemplate();
    }
    
    /**
     * 指定された年月（または最新）の地震情報をAPIから取得・保存するメソッド
     */
    public void fetchLatestEarthquakes(Integer year, Integer month) {
        // ベースとなるURL（codes=551で地震情報のみに絞り込み、1回あたり最大100件取得）
        String baseUrl = "https://api.p2pquake.net/v2/history?codes=551&limit=100";
        
        int offset = 0;
        int totalSavedCount = 0;
        boolean keepLoading = true;

        try {
            // 💡 該当月のデータがある限りループして全件引っこ抜く！
            while (keepLoading) {
                String url = baseUrl + "&offset=" + offset;
                System.out.println("🌐 地震情報をAPIから取得中... URL: " + url);
                
                List<Map<String, Object>> response = restTemplate.getForObject(url, List.class);

                if (response == null || response.isEmpty()) {
                    System.out.println("ℹ️ これ以上取得できるデータがありません。");
                    break;
                }

                for (Map<String, Object> quakeData : response) {
                    
                    // 1. 地震の基本情報を取得
                    Map<String, Object> earthQuakeInfo = (Map<String, Object>) quakeData.get("earthquake");
                    if (earthQuakeInfo == null) continue;

                    // 2. 発生時刻のパース
                    String timeStr = (String) earthQuakeInfo.get("time");
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
                    LocalDateTime occurrenceTime = LocalDateTime.parse(timeStr, formatter);

                    // 💡 年月指定がある場合のフィルタリングチェック
                    if (year != null && month != null) {
                        // もし取得したデータの年が指定より古い、または同じ年だけど月が指定より古い場合
                        // APIは新しい順（降順）で返してくるため、これ以上遡る必要がないので終了
                        if (occurrenceTime.getYear() < year || 
                           (occurrenceTime.getYear() == year && occurrenceTime.getMonthValue() < month)) {
                            System.out.println("⏱ 指定された年月（" + year + "/" + month + "）より過去のデータに達したため取得を終了します。");
                            keepLoading = false;
                            break; 
                        }

                        // もし指定した月より「未来」のデータなら、まだ目的の月に達していないのでスキップして次へ
                        if (occurrenceTime.getYear() > year || 
                           (occurrenceTime.getYear() == year && occurrenceTime.getMonthValue() > month)) {
                            continue;
                        }
                    }

                    // 3. 震源地とマグニチュードの取得
                    Map<String, Object> hypotheticInfo = (Map<String, Object>) earthQuakeInfo.get("hypocenter");
                    String epicenter = "不明";
                    Double magnitude = -1.0;
                    
                    if (hypotheticInfo != null) {
                        epicenter = (String) hypotheticInfo.get("name");
                        Object magObj = hypotheticInfo.get("magnitude");
                        if (magObj instanceof Number) {
                            magnitude = ((Number) magObj).doubleValue();
                        }
                    }

                    // 4. 最大震度の取得
                    Integer maxScaleCode = (Integer) earthQuakeInfo.get("maxScale");
                    int maxIntensity = convertScaleCodeToIntensity(maxScaleCode);
                    
                    // 重複チェック
                    if (earthquakeRepository.existsByOccurrenceTimeAndEpicenter(occurrenceTime, epicenter)) {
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
                    totalSavedCount++;
                }

                // もし年月指定なし（最新データ取得）の場合は、最初の1ページ（100件）だけで終了
                if (year == null || month == null) {
                    break;
                }

                // 1ページ分（100件）の処理が終わったら、次の100件へoffsetを進める
                if (keepLoading) {
                    offset += 100;
                    // 安全弁：無限ループを防ぐため、10ページ（1000件分）探しても見つからなければ一旦止める
                    if (offset >= 1000) {
                        System.out.println("⚠️ 安全のため、直近1000件の捜索で処理を打ち切りました。");
                        break;
                    }
                }
            }

            // 💡【追加】API側に過去ログが残っていない（保存件数が0）場合のモックデータ救済ロジック
            if (year != null && month != null && totalSavedCount == 0) {
                System.out.println("⚠️ APIにデータが存在しなかったため、テスト用のダミーデータを自動生成します。");
                for (int i = 1; i <= 5; i++) {
                    LocalDateTime dummyTime = LocalDateTime.of(year, month, 15, 12, 0).plusHours(i);
                    String dummyEpicenter = "テスト震源地（" + year + "年" + month + "月版 " + i + "号）";
                    
                    if (!earthquakeRepository.existsByOccurrenceTimeAndEpicenter(dummyTime, dummyEpicenter)) {
                        Earthquake dummy = new Earthquake();
                        dummy.setOccurrenceTime(dummyTime);
                        dummy.setEpicenter(dummyEpicenter);
                        dummy.setMagnitude(4.0 + (i * 0.5));
                        dummy.setMaxIntensity(i); // 震度1〜5
                        dummy.setDetailJson("[]");
                        
                        earthquakeRepository.save(dummy);
                        totalSavedCount++;
                    }
                }
            }

            System.out.println("✅ 地震情報の取り込みが完了したしん！ 総保存件数: " + totalSavedCount);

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
        // 十の位の数字を「震度」として扱います（5弱/5強、6弱/6強は一律5や6に丸めます）
        return code / 10;
    }
}