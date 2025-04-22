package com.sky.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.sky.constant.MessageConstant;
import com.sky.dto.UserLoginDTO;
import com.sky.entity.User;
import com.sky.mapper.UserMapper;
import com.sky.properties.WeChatProperties;
import com.sky.service.UserService;
import com.sky.utils.HttpClientUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.security.auth.login.LoginException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {
    public static final String USER_LOGIN = "https://api.weixin.qq.com/sns/jscode2session";
    @Autowired
    private WeChatProperties weChatProperties;
    @Autowired
    private UserMapper userMapper;
    @Override
    //微信登录
    public User login(UserLoginDTO userLoginDTO) throws LoginException {
        String openid = getOpenid(userLoginDTO);
        if(openid == null){
           throw new LoginException(MessageConstant.LOGIN_FAILED);
        }
        //如果不为空，判断是否第一次登录，如果是第一次登录，自动完成注册
        User user = userMapper.getByOpenid(openid);

        if(user == null){
            user = User.builder()
                    .createTime(LocalDateTime.now())
                    .openid(openid)
                    .build();
            userMapper.insert(user);
        }

        //返回用户信息
        return user;
    }

    private String getOpenid(UserLoginDTO userLoginDTO) {
        //调用微信接口服务获取openID
        Map<String, String> map=new HashMap<>();
        map.put("appid", weChatProperties.getAppid());
        map.put("secret", weChatProperties.getSecret());
        map.put("js_code", userLoginDTO.getCode());
        map.put("grant_type", "authorization_code");
        String json = HttpClientUtil.doGet(USER_LOGIN, map);
        //判断openID是否为空，如果为空则登录失败
        JSONObject jsonObject = JSONObject.parseObject(json);
        String openid = jsonObject.getString("openid");
        return openid;
    }
}
