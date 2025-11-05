package com.guodexian.openstack888.controller.catalog;

import lombok.Data;
import org.openstack4j.api.types.Facing;
import org.openstack4j.model.identity.v3.Endpoint;
import org.openstack4j.model.identity.v3.Service;

import java.util.List;
import java.util.stream.Collectors;

@Data
public class ServiceDTO {
    private String id;
    private String name;
    private String type;

    /** 优先 ADMIN -> PUBLIC -> INTERNAL 的主 URL */
    private String primaryUrl;

    /** 所有 URL 的字符串列表 */
    private List<String> allUrls;

    public static ServiceDTO from(Service s) {
        ServiceDTO dto = new ServiceDTO();
        dto.id = s.getId();
        dto.name = s.getName();
        if (dto.name == null || dto.name.trim().isEmpty()) {
            dto.name = s.getType();
        }
        dto.type = s.getType();

        if (s.getEndpoints() != null) {
            dto.allUrls = s.getEndpoints().stream()
                    .map(e -> e.getUrl() == null ? null : e.getUrl().toString())
                    .filter(u -> u != null && !u.isEmpty())
                    .collect(Collectors.toList());

            dto.primaryUrl = pickUrlByFacing(s.getEndpoints(), Facing.ADMIN);
            if (dto.primaryUrl == null) dto.primaryUrl = pickUrlByFacing(s.getEndpoints(), Facing.PUBLIC);
            if (dto.primaryUrl == null) dto.primaryUrl = pickUrlByFacing(s.getEndpoints(), Facing.INTERNAL);
            if (dto.primaryUrl == null && !dto.allUrls.isEmpty()) dto.primaryUrl = dto.allUrls.get(0);
        }
        return dto;
    }

    private static String pickUrlByFacing(List<? extends Endpoint> eps, Facing facing) {
        return eps.stream()
                .filter(e -> facing.equals(e.getIface()))
                .map(e -> e.getUrl() == null ? null : e.getUrl().toString())
                .filter(u -> u != null && !u.isEmpty())
                .findFirst()
                .orElse(null);
    }
}
