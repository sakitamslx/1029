package com.guodexian.openstack888.controller.network;

import lombok.Data;
import org.openstack4j.model.network.Network;
import org.openstack4j.model.network.Subnet;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class NetworkDTO {
    private String id;
    private String name;
    private Boolean shared;
    private Boolean adminUp;
    private Boolean external;
    private List<SubnetDTO> subnets;

    public static NetworkDTO from(Network n, List<Subnet> subs){
        NetworkDTO d = new NetworkDTO();
        d.id = n.getId();
        d.name = n.getName();
        d.shared = n.isShared();
        d.adminUp = n.isAdminStateUp();
        d.external = n.isRouterExternal();
        d.subnets = new ArrayList<>();
        if (subs != null){
            d.subnets = subs.stream().map(SubnetDTO::from).collect(Collectors.toList());
        }
        return d;
    }

    @Data
    public static class SubnetDTO {
        private String id;
        private String name;
        private String cidr;
        public static SubnetDTO from(Subnet s){
            SubnetDTO d = new SubnetDTO();
            d.id = s.getId();
            d.name = s.getName();
            d.cidr = s.getCidr();
            return d;
        }
    }
}
