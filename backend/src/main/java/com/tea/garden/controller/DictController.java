package com.tea.garden.controller;


import com.tea.garden.common.Result;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 字典：采茶季、地块状态、农事节点、寄送与预约状态（需求文档 5.2 GET /api/dict/{type}） */
@RestController
@RequestMapping("/api/dict")
public class DictController {

    private static final Map<String, List<Map<String, Object>>> DICT = new LinkedHashMap<>();

    static {
        DICT.put("season", items("明前", "明前", "雨前", "雨前", "谷雨", "谷雨", "秋茶", "秋茶"));
        DICT.put("plotStatus", pairs(new String[]{"0", "可认养"}, new String[]{"1", "已认养"}, new String[]{"2", "停用"}));
        DICT.put("plotLocation", items("东坡一垄", "东坡一垄", "南坡梯田", "南坡梯田", "西岭老丛", "西岭老丛"));
        DICT.put("variety", items("龙井 43", "龙井 43", "白叶一号", "白叶一号", "水仙", "水仙"));
        DICT.put("farmStage", pairs(new String[]{"1", "施肥"}, new String[]{"2", "修剪"},
                new String[]{"3", "采摘"}, new String[]{"4", "制茶"}));
        DICT.put("adoptionStatus", pairs(new String[]{"1", "生效中"}, new String[]{"2", "已到期"}));
        DICT.put("deliveryStatus", pairs(new String[]{"0", "待寄"}, new String[]{"1", "已寄出"}, new String[]{"2", "已签收"}));
        DICT.put("bookingStatus", pairs(new String[]{"0", "待核销"}, new String[]{"1", "已核销"}, new String[]{"2", "已取消"}));
        DICT.put("courseStatus", pairs(new String[]{"1", "开放"}, new String[]{"0", "停售"}));
        DICT.put("packageStatus", pairs(new String[]{"1", "在售"}, new String[]{"0", "下架"}));
        DICT.put("noticeStatus", pairs(new String[]{"0", "草稿"}, new String[]{"1", "已发布"}, new String[]{"2", "已下线"}));
        DICT.put("roleCode", items("operator", "茶园运营", "farmer", "茶农", "adopter", "认养人"));
        DICT.put("gender", items("1", "男", "2", "女"));
    }

    private static List<Map<String, Object>> items(String... kv) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("value", kv[i]);
            m.put("label", kv[i + 1]);
            list.add(m);
        }
        return list;
    }

    private static List<Map<String, Object>> pairs(String[]... kv) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (String[] p : kv) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("value", Integer.parseInt(p[0]));
            m.put("label", p[1]);
            list.add(m);
        }
        return list;
    }

    @GetMapping("/{type}")
    public Result<List<Map<String, Object>>> one(@PathVariable String type) {
        return Result.ok(DICT.getOrDefault(type, new ArrayList<>()));
    }

    @GetMapping("/all")
    public Result<Map<String, List<Map<String, Object>>>> all() {
        return Result.ok(DICT);
    }
}
