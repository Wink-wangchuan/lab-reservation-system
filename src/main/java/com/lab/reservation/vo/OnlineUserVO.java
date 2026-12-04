package com.lab.reservation.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 在线用户信息
 *
 * <p>同时作为 Redis 缓存对象与接口返回对象：时间统一存毫秒时间戳并附带格式化字符串，
 * 避免 JSON 序列化对 {@code LocalDateTime} 的类型依赖。</p>
 *
 * @author LabWise
 * @since 4.7.0
 */
@Data
public class OnlineUserVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;
    private String username;
    private String realName;
    private String avatar;
    private String ip;
    private String userAgent;

    /** 登录时间（毫秒时间戳） */
    private Long loginAt;
    private String loginTime;

    /** 最近活跃时间（毫秒时间戳） */
    private Long lastSeenAt;
    private String lastSeen;

    /** 是否为当前登录用户本人 */
    private Boolean self;
}
