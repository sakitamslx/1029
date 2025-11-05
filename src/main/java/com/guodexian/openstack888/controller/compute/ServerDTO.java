package com.guodexian.openstack888.controller.compute;

import lombok.Data;
import org.openstack4j.model.compute.Address;
import org.openstack4j.model.compute.Addresses;
import org.openstack4j.model.compute.Server;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
public class ServerDTO {
    private String id;
    private String name;
    private String status;
    private String flavorId;
    private String flavorName;
    private String imageId;
    private String imageName;
    private List<String> ips;
    private String created;

    public static ServerDTO from(Server s){
        ServerDTO d = new ServerDTO();
        d.id = s.getId();
        d.name = s.getName();
        d.status = s.getStatus() == null ? null : s.getStatus().name();
        d.flavorId = s.getFlavorId();
        d.imageId = s.getImageId();
        d.ips = extractIps(s.getAddresses());
        if (s.getCreated() != null) {
            d.created = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(s.getCreated());
        }
        return d;
    }

    private static List<String> extractIps(Addresses addresses){
        List<String> list = new ArrayList<>();
        if (addresses == null || addresses.getAddresses() == null) return list;
        for (Map.Entry<String, List<? extends Address>> e : addresses.getAddresses().entrySet()){
            if (e.getValue() == null) continue;
            list.addAll(e.getValue().stream().map(Address::getAddr).collect(Collectors.toList()));
        }
        return list;
    }
}
