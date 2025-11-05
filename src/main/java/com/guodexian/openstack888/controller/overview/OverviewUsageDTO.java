package com.guodexian.openstack888.controller.overview;

import lombok.Data;

@Data
public class OverviewUsageDTO {
    private boolean supported;
    private double vcpuHours;
    private double ramMbHours;
    private double totalHours;
    private int serverCount;
    private String message;
}
