package com.guodexian.openstack888.controller.overview;

import com.guodexian.openstack888.controller.catalog.dto.MyResponse;
import com.guodexian.openstack888.util.OSClientHolder;
import org.openstack4j.api.OSClient;
import org.openstack4j.model.compute.Limits;
import org.openstack4j.model.compute.AbsoluteLimit;
import org.openstack4j.model.storage.block.Volume;
import org.openstack4j.model.storage.block.VolumeSnapshot;
import org.springframework.http.MediaType;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpSession;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/overview")
public class OverviewController {

    @GetMapping
    public String index(HttpSession session){
        return OSClientHolder.get(session) == null ? "redirect:/auth/login" : "overview/index";
    }

    @GetMapping(value = "/data", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<OverviewDTO> data(HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");

        OverviewDTO dto = new OverviewDTO();

        try {
            Limits limits = os.compute().quotaSets().limits();
            if (limits != null && limits.getAbsolute() != null) {
                AbsoluteLimit a = limits.getAbsolute();
                dto.setInstancesLimit(safe(a.getMaxTotalInstances()));
                dto.setInstancesUsed(safe(a.getTotalInstancesUsed()));
                dto.setCoresLimit(safe(a.getMaxTotalCores()));
                dto.setCoresUsed(safe(a.getTotalCoresUsed()));
                dto.setRamLimitMB(safe(a.getMaxTotalRAMSize()));
                dto.setRamUsedMB(safe(a.getTotalRAMUsed()));
                dto.setFloatingIpsLimit(safe(a.getMaxTotalFloatingIps()));
                dto.setFloatingIpsUsed(safe(a.getTotalFloatingIpsUsed()));
                try { dto.setSecurityGroupsLimit(safe(a.getMaxSecurityGroups())); } catch (Throwable ignore) {}
                try { dto.setSecurityGroupsUsed(safe(a.getTotalSecurityGroupsUsed())); } catch (Throwable ignore) {}
                try { dto.setVolumesLimit(safeObj(a.getMaxTotalVolumes())); } catch (Throwable ignore) {}
                try { dto.setVolumesUsed(safe(a.getTotalVolumesUsed())); } catch (Throwable ignore) {}
                try { dto.setGigabytesLimit(safeObj(a.getMaxTotalVolumeGigabytes())); } catch (Throwable ignore) {}
                try { dto.setGigabytesUsed(safe(a.getTotalVolumeGigabytesUsed())); } catch (Throwable ignore) {}
                // 部分环境不在 compute limits 暴露快照配额，跳过
            }
        } catch (Exception ignored) {}

        try {
            List<? extends Volume> vols = os.blockStorage().volumes().list();
            int used = vols == null ? 0 : vols.size();
            int sizeGb = 0;
            if (vols != null) {
                for (Volume v : vols) {
                    Integer sz = v.getSize();
                    sizeGb += (sz == null ? 0 : sz);
                }
            }
            dto.setVolumesUsed(used);
            dto.setGigabytesUsed(sizeGb);
        } catch (Exception ignored) {}

        try {
            List<? extends VolumeSnapshot> snaps = os.blockStorage().snapshots().list();
            dto.setSnapshotsUsed(snaps == null ? 0 : snaps.size());
        } catch (Exception ignored) {}

        try {
            // Networking 配额接口在部分 SDK 版本不可用，先仅统计使用量
            try { dto.setNetworksUsed(os.networking().network().list().size()); } catch (Throwable ignore) {}
            try { dto.setRoutersUsed(os.networking().router().list().size()); } catch (Throwable ignore) {}
            try { dto.setPortsUsed(os.networking().port().list().size()); } catch (Throwable ignore) {}
        } catch (Exception ignored) {}

        return MyResponse.ok(dto);
    }

    private static int safe(Integer v){ return v == null ? 0 : v; }
    private static Integer safeObj(Integer v){ return v; }

    @GetMapping(value = "/usage", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<OverviewUsageDTO> usage(HttpSession session,
                                              @RequestParam String start,
                                              @RequestParam String end) {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");

        OverviewUsageDTO dto = new OverviewUsageDTO();
        try {
            String base = pickServiceUrl(os, "compute");
            if (base == null) {
                dto.setSupported(false);
                dto.setMessage("未找到 compute 端点");
                return MyResponse.ok(dto);
            }
            // 规范化结尾斜杠
            if (base.endsWith("/")) base = base.substring(0, base.length()-1);

            String projectId = os.getToken().getProject().getId();
            String url1 = String.format(Locale.ROOT, "%s/os-simple-tenant-usage/%s?start=%s&end=%s", base, projectId, start, end);
            String url2 = String.format(Locale.ROOT, "%s/os-simple-tenant-usage?tenant_id=%s&start=%s&end=%s", base, projectId, start, end);

            RestTemplate rt = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Auth-Token", os.getToken().getId());

            OverviewUsageDTO parsed = tryFetchUsage(rt, headers, url1);
            if (parsed == null) parsed = tryFetchUsage(rt, headers, url2);

            if (parsed != null) {
                parsed.setSupported(true);
                return MyResponse.ok(parsed);
            }
            dto.setSupported(false);
            dto.setMessage("API 不可用或无权限");
            return MyResponse.ok(dto);
        } catch (Exception e) {
            dto.setSupported(false);
            dto.setMessage(e.getMessage());
            return MyResponse.ok(dto);
        }
    }

    private static OverviewUsageDTO tryFetchUsage(RestTemplate rt, HttpHeaders headers, String url){
        try {
            ResponseEntity<Map> resp = rt.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) return null;
            Map body = resp.getBody();
            Object tu = body.get("tenant_usage");
            if (!(tu instanceof Map)) return null;
            Map usage = (Map) tu;
            OverviewUsageDTO dto = new OverviewUsageDTO();
            dto.setTotalHours(asDouble(usage.get("total_hours")));
            dto.setVcpuHours(asDouble(usage.get("total_vcpus_usage")));
            dto.setRamMbHours(asDouble(usage.get("total_memory_mb_usage")));
            Object servers = usage.get("server_usages");
            if (servers instanceof List) dto.setServerCount(((List) servers).size());
            return dto;
        } catch (Exception ignore) {
            return null;
        }
    }

    private static double asDouble(Object o){
        if (o == null) return 0.0;
        if (o instanceof Number) return ((Number) o).doubleValue();
        try { return Double.parseDouble(String.valueOf(o)); } catch (Exception e){ return 0.0; }
    }

    private static String pickServiceUrl(OSClient.OSClientV3 os, String type){
        try {
            List<? extends org.openstack4j.model.identity.v3.Service> svcs = os.getToken().getCatalog();
            if (svcs == null) return null;
            for (org.openstack4j.model.identity.v3.Service s : svcs) {
                if (type.equalsIgnoreCase(s.getType())) {
                    // 优先 PUBLIC -> INTERNAL -> ADMIN
                    String[] faces = new String[]{"PUBLIC", "INTERNAL", "ADMIN"};
                    for (String f : faces) {
                        for (org.openstack4j.model.identity.v3.Endpoint ep : s.getEndpoints()) {
                            if (ep.getIface() != null && f.equalsIgnoreCase(ep.getIface().name())) {
                                if (ep.getUrl() != null) return ep.getUrl().toString();
                            }
                        }
                    }
                }
            }
        } catch (Exception ignore) {}
        return null;
    }
}
