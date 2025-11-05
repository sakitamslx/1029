package com.guodexian.openstack888.controller.overview;

import lombok.Data;

@Data
public class OverviewDTO {
    // Compute
    private int instancesUsed;
    private int instancesLimit;
    private int coresUsed;
    private int coresLimit;
    private int ramUsedMB;
    private int ramLimitMB;
    private int securityGroupsUsed;
    private int securityGroupsLimit;
    private int floatingIpsUsed;
    private int floatingIpsLimit;

    // Block Storage
    private int volumesUsed;
    private Integer volumesLimit; // nullable if unavailable
    private int snapshotsUsed;
    private Integer snapshotsLimit; // nullable if unavailable
    private int gigabytesUsed; // sum of volume sizes (GB)
    private Integer gigabytesLimit; // nullable if unavailable

    // Network
    private int networksUsed;
    private Integer networksLimit; // nullable if unavailable
    private int routersUsed;
    private Integer routersLimit; // nullable if unavailable
    private int portsUsed;
    private Integer portsLimit; // nullable if unavailable
}
