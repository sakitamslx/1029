package com.guodexian.openstack888.controller.catalog.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class ServiceLite {
    private String id;
    private String name;
    private String type;
    private List<EndpointLite> endpoints;
}


