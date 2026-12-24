package com.example.blog.config;

import com.example.blog.common.TimeUtil;
import com.example.blog.entity.Setting;
import com.example.blog.entity.User;
import com.example.blog.mapper.SettingMapper;
import com.example.blog.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserMapper userMapper;
    private final SettingMapper settingMapper;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public DataSeeder(UserMapper userMapper,
                      SettingMapper settingMapper,
                      PasswordEncoder passwordEncoder,
                      AppProperties props) {
        this.userMapper = userMapper;
        this.settingMapper = settingMapper;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    public void run(String... args) throws Exception {
        Files.createDirectories(Paths.get(props.getUploadDir()).toAbsolutePath().normalize());

        Long userCount = userMapper.selectCount(null);
        if (userCount == null || userCount == 0) {
            User admin = new User();
            admin.setEmail(props.getAdmin().getEmail());
            admin.setName(props.getAdmin().getName());
            admin.setPasswordHash(passwordEncoder.encode(props.getAdmin().getPassword()));
            admin.setRole("ADMIN");
            admin.setCreatedAt(TimeUtil.nowUtc());
            userMapper.insert(admin);
            log.info("Seeded administrator account: {} (password from ADMIN_PASSWORD)", admin.getEmail());
        }

        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("site_title", "我的技术博客");
        defaults.put("site_description", "记录编程、架构与折腾的日常。");
        defaults.put("site_subtitle", "写代码，也写思考");
        defaults.put("site_author", props.getAdmin().getName());
        defaults.put("site_footer", "用代码和文字记录成长");
        defaults.put("social_github", "");
        defaults.put("social_email", props.getAdmin().getEmail());
        defaults.put("site_keywords", "技术博客,编程,架构");
        defaults.put("site_about", "这里是我的个人技术博客，记录学习与工作中的思考。");
        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            if (settingMapper.findValue(entry.getKey()) == null) {
                Setting setting = new Setting();
                setting.setSettingKey(entry.getKey());
                setting.setSettingValue(entry.getValue());
                settingMapper.insert(setting);
            }
        }
    }
}
