package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Setting;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SettingMapper extends BaseMapper<Setting> {

    @Select("SELECT setting_value FROM setting WHERE setting_key = #{key} LIMIT 1")
    String findValue(String key);
}
