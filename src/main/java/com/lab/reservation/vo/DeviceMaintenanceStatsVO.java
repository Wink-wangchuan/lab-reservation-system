package com.lab.reservation.vo;

import lombok.Data;

/**
 * 设备维保概览统计
 *
 * @author LabWise
 * @since 4.7.0
 */
@Data
public class DeviceMaintenanceStatsVO {

    /** 维保记录总数 */
    private Long total;

    /** 30 天内到期（含逾期） */
    private Long dueSoon;

    /** 已逾期未维保 */
    private Long overdue;

    /** 本月已维保 */
    private Long thisMonth;
}
