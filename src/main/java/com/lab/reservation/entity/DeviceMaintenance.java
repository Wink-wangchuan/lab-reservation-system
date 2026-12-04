package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.lab.reservation.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 设备维保台账实体
 *
 * <p>记录设备每一次保养/校准/维修的执行情况，并通过「下次维保日期」驱动到期提醒：
 * 保养计划到期前 30 天进入待办，逾期未处理在列表中高亮提示。</p>
 *
 * <p>设备编号/名称/实验室为登记时的冗余快照：设备台账后续改名或转移，
 * 历史维保记录仍保留当时的归属信息，不会因为主数据变化而失真。</p>
 *
 * @author LabWise
 * @since 4.7.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("device_maintenance")
public class DeviceMaintenance extends BaseEntity {

    /** 乐观锁版本号：防止多人并发编辑同一条维保记录互相覆盖 */
    @Version
    private Integer version;

    /** 设备ID */
    private Long deviceId;

    /** 设备编号（冗余快照） */
    private String deviceCode;

    /** 设备名称（冗余快照） */
    private String deviceName;

    /** 所属实验室ID（冗余快照） */
    private Long labId;

    /** 所属实验室名称（冗余快照） */
    private String labName;

    /** 维保类型：ROUTINE 例行保养 / CALIBRATION 校准 / PREVENTIVE 预防性维护 / REPAIR 故障维修 / OTHER 其他 */
    private String maintenanceType;

    /** 本次维保执行日期 */
    private LocalDate maintainDate;

    /** 下次维保日期（为空表示无需周期性维保） */
    private LocalDate nextMaintainDate;

    /** 维保人 */
    private String maintainer;

    /** 维保费用 */
    private BigDecimal cost;

    /** 维保内容与结果 */
    private String result;

    /** 状态：1 已完成 0 计划中 */
    private Integer status;

    /** 备注 */
    private String remark;
}
