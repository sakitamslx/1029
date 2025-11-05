package com.guodexian.openstack888.controller.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EndpointLite {
    private String id;
    private String type;
    private String description;
    private String name;
    private String region;
    private String url;
    private String links;
    private Boolean enabled;

    @JsonProperty("interface")
    private String iface;

    @JsonProperty("service_id")
    private String serviceId;

    @JsonProperty("region_id")
    private String regionId;
}


