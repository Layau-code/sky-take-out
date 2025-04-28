package com.sky.mapper;

import com.sky.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.Map;

@Mapper
public interface UserMapper {
    @Select("select * from user where openid =#{openid}")
    User getByOpenid(String openid);

    void insert(User user);

    User getById(Long userId);

    Integer countNewByDate(LocalDateTime beginTime, LocalDateTime endTime);

    Integer countTotalByDate(LocalDateTime endTime);

    Integer countByMap(Map map);
}
