package com.guodexian.openstack888.controller.swift;

import lombok.Data;
import java.util.Date;

@Data
public class SwiftObjectDTO {
    private String name;
    private Long sizeBytes;
    private Date lastModified;
}
