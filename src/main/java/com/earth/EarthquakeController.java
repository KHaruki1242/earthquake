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
        // 💡 修正：最新順で取得するように変更！
        List<Earthquake> quakes = earthquakeRepository.findAllByOrderByOccurrenceTimeDesc();
        model.addAttribute("quakes", quakes);
        return "quake-list";
    }

    // 💡 最新データをAPIから取得してDBを更新するボタン用
    @PostMapping("/quake/update")
    public String updateEarthquakes() {
        // サービスを呼び出して最新10件を取得・保存
        earthquakeService.fetchLatestEarthquakes();
        
        // 処理が終わったら一覧画面にリダイレクト
        return "redirect:/quake";
    }
    
 // 💡 最終進化版：詳細ページ
    @GetMapping("/quake/detail/{id}")
    public String showDetail(@org.springframework.web.bind.annotation.PathVariable Long id, Model model) {
        Earthquake quake = earthquakeRepository.findById(id).orElseThrow();
        model.addAttribute("quake", quake);
        
        // 震度ごとに地域を分類するリストを用意
        java.util.List<String> shindo3List = new java.util.ArrayList<>();
        java.util.List<String> shindo2List = new java.util.ArrayList<>();
        java.util.List<String> shindo1List = new java.util.ArrayList<>();
        java.util.List<String> shindoOtherList = new java.util.ArrayList<>();

        try {
            if (quake.getDetailJson() != null && !quake.getDetailJson().isEmpty()) {
                // 💡 Jacksonを使わず、文字列分割（[,]や=）だけで泥臭く、かつ確実にデータを抜き出す技
                String raw = quake.getDetailJson().replace("[", "").replace("]", "");
                String[] items = raw.split("\\}, \\{");
                
                for (String item : items) {
                    item = item.replace("{", "").replace("}", "");
                    String[] fields = item.split(", ");
                    
                    String addr = null;
                    String pref = null;
                    Integer scale = null;
                    
                    for (String field : fields) {
                        String[] kv = field.split("=");
                        if (kv.length == 2) {
                            String key = kv[0].trim();
                            String val = kv[1].trim();
                            if (key.equals("addr")) addr = val;
                            if (key.equals("pref")) pref = val;
                            if (key.equals("scale")) scale = Integer.parseInt(val);
                        }
                    }
                    
                    if (scale == null) continue;
                    String targetName = (addr != null && !addr.equals("null")) ? addr : pref;
                    if (targetName == null) continue;
                    
                    // 震度コードで振り分け
                    if (scale == 30) {
                        shindo3List.add(targetName);
                    } else if (scale == 20) {
                        shindo2List.add(targetName);
                    } else if (scale == 10) {
                        shindo1List.add(targetName);
                    } else if (scale > 30) {
                        shindoOtherList.add(targetName + "(震度4以上)");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 画面にそれぞれのリストを渡す
        model.addAttribute("shindo3", shindo3List);
        model.addAttribute("shindo2", shindo2List);
        model.addAttribute("shindo1", shindo1List);
        model.addAttribute("shindoOther", shindoOtherList);
        
        return "quake-detail";
    }
 
    
}