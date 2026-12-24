package com.example.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.blog.entity.Setting;
import com.example.blog.mapper.SettingMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SettingsService {

    public static final List<String> PUBLIC_KEYS = List.of(
            "site_title", "site_description", "site_subtitle", "site_author",
            "site_footer", "social_github", "social_email", "site_keywords", "site_about");

    private final SettingMapper settingMapper;

    public SettingsService(SettingMapper settingMapper) {
        this.settingMapper = settingMapper;
    }

    public Map<String, String> getAll() {
        Map<String, String> map = new LinkedHashMap<>();
        for (Setting setting : settingMapper.selectList(null)) {
            map.put(setting.getSettingKey(), setting.getSettingValue());
        }
        return map;
    }

    public Map<String, String> getPublic() {
        Map<String, String> all = getAll();
        Map<String, String> result = new LinkedHashMap<>();
        for (String key : PUBLIC_KEYS) {
            if (all.containsKey(key)) {
                result.put(key, all.get(key));
            }
        }
        return result;
    }

    @Transactional
    public void update(Map<String, String> incoming) {
        if (incoming == null) {
            return;
        }
        for (Map.Entry<String, String> entry : incoming.entrySet()) {
            String key = entry.getKey() == null ? "" : entry.getKey().trim();
            if (key.isEmpty() || key.length() > 100) {
                continue;
            }
            String value = entry.getValue() == null ? "" : entry.getValue();
            Setting existing = settingMapper.selectOne(new QueryWrapper<Setting>().eq("setting_key", key).last("LIMIT 1"));
            if (existing == null) {
                Setting setting = new Setting();
                setting.setSettingKey(key);
                setting.setSettingValue(value);
                settingMapper.insert(setting);
            } else {
                existing.setSettingValue(value);
                settingMapper.updateById(existing);
            }
        }
    }
}
