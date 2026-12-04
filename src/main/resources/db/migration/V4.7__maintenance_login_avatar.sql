-- ============================================================================
-- v4.7 业务完善（Flyway 迁移脚本）
--
-- 覆盖：
--   1. 设备维保台账 device_maintenance（含下次维保日期，驱动到期提醒）
--   2. 登录日志 sys_login_log（登录成功/失败审计）
--   3. 新增权限：设备维保、登录日志、在线用户，并授权到角色
--
-- 所有语句幂等：可重复执行，不覆盖既有业务数据。
-- ============================================================================

-- ---------- 1. 设备维保台账 ----------
CREATE TABLE IF NOT EXISTS device_maintenance (
    id                 BIGINT       NOT NULL COMMENT '主键ID(雪花)',
    device_id          BIGINT       NOT NULL COMMENT '设备ID',
    device_code        VARCHAR(64)  DEFAULT NULL COMMENT '设备编号(冗余快照)',
    device_name        VARCHAR(128) DEFAULT NULL COMMENT '设备名称(冗余快照)',
    lab_id             BIGINT       DEFAULT NULL COMMENT '所属实验室ID(冗余快照)',
    lab_name           VARCHAR(128) DEFAULT NULL COMMENT '所属实验室名称(冗余快照)',
    maintenance_type   VARCHAR(20)  NOT NULL DEFAULT 'ROUTINE' COMMENT '类型 ROUTINE/CALIBRATION/PREVENTIVE/REPAIR/OTHER',
    maintain_date      DATE         NOT NULL COMMENT '本次维保日期',
    next_maintain_date DATE         DEFAULT NULL COMMENT '下次维保日期(为空表示无需周期维保)',
    maintainer         VARCHAR(64)  DEFAULT NULL COMMENT '维保人',
    cost               DECIMAL(12,2) DEFAULT NULL COMMENT '维保费用',
    result             VARCHAR(1024) DEFAULT NULL COMMENT '维保内容与结果',
    status             TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 0计划中 1已完成',
    remark             VARCHAR(512) DEFAULT NULL COMMENT '备注',
    version            INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted            TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_maint_device (device_id),
    KEY idx_maint_lab (lab_id),
    KEY idx_maint_next (next_maintain_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='设备维保台账';

-- ---------- 2. 登录日志 ----------
CREATE TABLE IF NOT EXISTS sys_login_log (
    id          BIGINT       NOT NULL COMMENT '主键ID(雪花)',
    username    VARCHAR(50)  DEFAULT NULL COMMENT '登录账号',
    user_id     BIGINT       DEFAULT NULL COMMENT '用户ID(账号不存在时为空)',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '用户姓名快照',
    ip          VARCHAR(64)  DEFAULT NULL COMMENT '登录IP',
    user_agent  VARCHAR(255) DEFAULT NULL COMMENT '浏览器User-Agent',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '结果 1成功 0失败',
    message     VARCHAR(255) DEFAULT NULL COMMENT '结果说明/失败原因',
    login_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    PRIMARY KEY (id),
    KEY idx_loginlog_name (username),
    KEY idx_loginlog_time (login_time),
    KEY idx_loginlog_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='登录日志';

-- ---------- 3. 权限 ----------
INSERT IGNORE INTO sys_permission (id, parent_id, perm_name, perm_code, perm_type, sort) VALUES
(2401, 0,    '设备维保',     'device:maintenance',         1, 16),
(2402, 2401, '维保记录查询', 'device:maintenance:list',    2, 1),
(2403, 2401, '维保记录维护', 'device:maintenance:manage',  2, 2),
(2501, 0,    '登录日志',     'system:loginlog',            1, 17),
(2502, 2501, '登录日志查询', 'system:loginlog:list',       2, 1),
(2601, 0,    '在线用户',     'system:online',              1, 18),
(2602, 2601, '在线用户查看', 'system:online:list',         2, 1),
(2603, 2601, '强制下线',     'system:online:kick',         2, 2);

-- 超级管理员：全部新权限
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT CONCAT(96000 + p.id), 1, p.id FROM sys_permission p
WHERE p.perm_code IN ('device:maintenance', 'device:maintenance:list', 'device:maintenance:manage',
                      'system:loginlog', 'system:loginlog:list',
                      'system:online', 'system:online:list', 'system:online:kick');

-- 实验室管理员：维保维护 + 登录日志查询 + 在线列表查看（强制下线保留给超管）
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT CONCAT(97000 + p.id), 2, p.id FROM sys_permission p
WHERE p.perm_code IN ('device:maintenance', 'device:maintenance:list', 'device:maintenance:manage',
                      'system:loginlog', 'system:loginlog:list',
                      'system:online', 'system:online:list');
