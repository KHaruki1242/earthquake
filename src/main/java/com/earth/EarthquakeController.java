package com.earth;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
 // 💡 修正：年月フィルター対応版の一覧画面
 // 💡 最終進化版：年月フィルター ＆ ページネーション対応
    @GetMapping("/quake")
    public String showQuakeList(
            @org.springframework.web.bind.annotation.RequestParam(value = "year", required = false) Integer year,
            @org.springframework.web.bind.annotation.RequestParam(value = "month", required = false) Integer month,
            @org.springframework.web.bind.annotation.RequestParam(value = "page", defaultValue = "0") int page, // ページ番号（0からスタート）
            Model model) {
        
        if (year == null) year = 2026;
        if (month == null) month = 6;

        java.time.LocalDateTime start = java.time.LocalDateTime.of(year, month, 1, 0, 0, 0);
        java.time.YearMonth yearMonth = java.time.YearMonth.of(year, month);
        java.time.LocalDateTime end = java.time.LocalDateTime.of(year, month, yearMonth.lengthOfMonth(), 23, 59, 59);

        // 💡 1ページあたり「10件」ずつ表示する設定を作成
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, 10);
        
        // DBからその期間のデータをページング付きで取得（これで10件制限を突破して過去データもすべて追えます）
        org.springframework.data.domain.Page<Earthquake> quakePage = earthquakeRepository.findByOccurrenceTimeBetweenOrderByOccurrenceTimeDesc(start, end, pageable);
        
        // 画面には、そのページのリスト部分を渡す
        model.addAttribute("quakes", quakePage.getContent());
        
        // 💡 ページ連動に必要な情報を画面に渡す
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", quakePage.getTotalPages());
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        
        return "quake-list";
    }
    
    
    // 💡 最新データをAPIから取得してDBを更新するボタン用
    @PostMapping("/quake/update")
    public String updateQuake(
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "month", required = false) Integer month) {
        
        System.out.println("📥 更新リクエストを受信しました: year=" + year + ", month=" + month);
        
        // 1. 指定された年月のデータをAPIから根こそぎ取得してDBに保存
        earthquakeService.fetchLatestEarthquakes(year, month);
        
        // 2. 年月が指定されていた場合は、その年月の画面（例: /quake?year=2026&month=5）に戻す
        if (year != null && month != null) {
            return "redirect:/quake?year=" + year + "&month=" + month;
        }
        
        // 年月がない場合はデフォルトの最新画面に戻す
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