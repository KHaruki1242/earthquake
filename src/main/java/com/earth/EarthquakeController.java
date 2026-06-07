package com.earth;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class EarthquakeController {

    private final EarthquakeService earthquakeService;
    private final EarthquakeRepository earthquakeRepository;

    // コンストラクタインジェクション
    public EarthquakeController(EarthquakeService earthquakeService, EarthquakeRepository earthquakeRepository) {
        this.earthquakeService = earthquakeService;
        this.earthquakeRepository = earthquakeRepository;
    }

    // 💡 地震情報の一覧画面を表示 (http://localhost:8080/quake)
    @GetMapping("/quake")
    public String showQuakeList(Model model) {
        // DBから保存されている地震データを全件取得
        List<Earthquake> quakes = earthquakeRepository.findAll();
        
        // 画面（HTML）にデータを渡す
        model.addAttribute("quakes", quakes);
        
        return "quake-list"; // 後ほど作成する HTML のファイル名
    }

    // 💡 最新データをAPIから取得してDBを更新するボタン用
    @PostMapping("/quake/update")
    public String updateEarthquakes() {
        // サービスを呼び出して最新10件を取得・保存
        earthquakeService.fetchLatestEarthquakes();
        
        // 処理が終わったら一覧画面にリダイレクト
        return "redirect:/quake";
    }
}