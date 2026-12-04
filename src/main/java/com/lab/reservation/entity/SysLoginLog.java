package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 登录日志实体
 *
 * <p>记录每次登录尝试（成功与失败），用于安全审计与异常登录排查。
 * 失败原因写入 {@code message}，包括账号不存在、密码错误、账号锁定/禁用等。</p>
 *
 * @author LabWise
 * @since 4.7.0
 */
@Data
@TableName("sys_login_log")
public class SysLoginLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID（雪花算法） */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 登录账号（失败时可能是未注册的账号） */
    private String username;

    /** 用户ID（账号不存在时为空） */
    private Long userId;

    /** 用户姓名快照 */
    private String realName;

    /** 登录 IP */
    private String ip;

    /** 浏览器 User-Agent */
    private String userAgent;

    /** 结果：1 成功 0 失败 */
    private Integer status;

    /** 结果说明/失败原因 */
    private String message;

    /** 登录时间 */
    private LocalDateTime loginTime;
}
