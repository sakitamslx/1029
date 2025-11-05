package com.guodexian.openstack888.controller.volume;

import lombok.Data;
import org.openstack4j.model.storage.block.Volume;

import java.text.SimpleDateFormat;

@Data
public class VolumeDTO {
    private String id;
    private String name;
    private Integer size; // GB
    private String status;
    private Boolean bootable;
    private String created;

    public static VolumeDTO from(Volume v){
        VolumeDTO d = new VolumeDTO();
        d.id = v.getId();
        d.name = v.getName();
        d.size = v.getSize();
        d.status = v.getStatus() == null ? null : v.getStatus().name();
        d.bootable = v.bootable();
        if (v.getCreated() != null) {
            d.created = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(v.getCreated());
        }
        return d;
    }
}
