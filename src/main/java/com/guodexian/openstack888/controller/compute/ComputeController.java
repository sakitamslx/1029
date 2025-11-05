package com.guodexian.openstack888.controller.compute;

import com.guodexian.openstack888.controller.catalog.dto.MyResponse;
import com.guodexian.openstack888.util.OSClientHolder;
import org.openstack4j.api.OSClient;
import org.openstack4j.model.common.ActionResponse;
import org.openstack4j.model.compute.Server;
import org.openstack4j.model.compute.RebootType;
import org.openstack4j.model.compute.Action;
import org.openstack4j.model.compute.Flavor;
import org.openstack4j.model.compute.ServerCreate;
import org.openstack4j.api.Builders;
import org.openstack4j.model.compute.builder.ServerCreateBuilder;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/compute")
public class ComputeController {

    @GetMapping
    public String index(HttpSession session) {
        return OSClientHolder.get(session) == null ? "redirect:/auth/login" : "compute/index";
    }

    @GetMapping(value = "/servers", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<List<ServerDTO>> listServers(HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        List<? extends Server> servers = os.compute().servers().list();

        // 构建口味与镜像的名称映射
        Map<String,String> flavorMap = new HashMap<>();
        try {
            List<? extends Flavor> flvs = os.compute().flavors().list();
            if (flvs != null) for (Flavor f : flvs) flavorMap.put(f.getId(), f.getName());
        } catch (Throwable ignore) {}

        Map<String,String> imageMap = new HashMap<>();
        try {
            List<? extends org.openstack4j.model.image.Image> imgs = os.images().list();
            if (imgs != null) for (org.openstack4j.model.image.Image i : imgs) imageMap.put(i.getId(), i.getName());
        } catch (Throwable ignore) {
            try {
                List<? extends org.openstack4j.model.image.v2.Image> imgs2 = os.imagesV2().list();
                if (imgs2 != null) for (org.openstack4j.model.image.v2.Image i : imgs2) imageMap.put(i.getId(), i.getName());
            } catch (Throwable ignore2) {}
        }

        List<ServerDTO> dtos = servers.stream().map(s -> {
            ServerDTO d = ServerDTO.from(s);
            if (d.getFlavorId() != null) d.setFlavorName(flavorMap.get(d.getFlavorId()));
            if (d.getImageId() != null) d.setImageName(imageMap.get(d.getImageId()));
            return d;
        }).collect(Collectors.toList());
        return MyResponse.ok(dtos, dtos.size());
    }

    @GetMapping(value = "/meta", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<Map<String, Object>> meta(HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        Map<String,Object> out = new HashMap<>();
        try {
            List<? extends Flavor> flvs = os.compute().flavors().list();
            List<Map<String,String>> flavorList = new ArrayList<>();
            if (flvs != null) {
                for (Flavor f : flvs) {
                    try {
                        flavorList.add(idName(f.getId(), f.getName()));
                    } catch (Throwable ignore2) {}
                }
            }
            out.put("flavors", flavorList);
        } catch (Throwable ignore) { out.put("flavors", Collections.emptyList()); }
        try {
            List<? extends org.openstack4j.model.image.Image> imgs = os.images().list();
            List<Map<String,String>> imageList = new ArrayList<>();
            if (imgs != null) {
                for (org.openstack4j.model.image.Image img : imgs) {
                    try {
                        imageList.add(idName(img.getId(), img.getName()));
                    } catch (Throwable ignore2) {}
                }
            }
            out.put("images", imageList);
        } catch (Throwable ignore) {
            try {
                List<? extends org.openstack4j.model.image.v2.Image> imgs2 = os.imagesV2().list();
                List<Map<String,String>> imageList2 = new ArrayList<>();
                if (imgs2 != null) {
                    for (org.openstack4j.model.image.v2.Image img : imgs2) {
                        try {
                            imageList2.add(idName(img.getId(), img.getName()));
                        } catch (Throwable ignore3) {}
                    }
                }
                out.put("images", imageList2);
            } catch (Throwable ignore2) { out.put("images", Collections.emptyList()); }
        }
        try {
            List<? extends org.openstack4j.model.network.Network> nets = os.networking().network().list();
            List<Map<String,String>> netList = new ArrayList<>();
            if (nets != null) {
                for (org.openstack4j.model.network.Network net : nets) {
                    try {
                        netList.add(idName(net.getId(), net.getName()));
                    } catch (Throwable ignore2) {}
                }
            }
            out.put("networks", netList);
        } catch (Throwable ignore) { out.put("networks", Collections.emptyList()); }
        return MyResponse.ok(out);
    }

    private static Map<String,String> idName(String id, String name){
        Map<String,String> m = new HashMap<>(); m.put("id", id); m.put("name", name); return m;
    }

    @PostMapping(value = "/create", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public MyResponse<String> create(@RequestParam String name,
                                     @RequestParam String imageId,
                                     @RequestParam String flavorId,
                                     @RequestParam String networkId,
                                     @RequestParam(required = false) String keypair,
                                     HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        try {
            ServerCreateBuilder sb = Builders.server()
                    .name(name)
                    .image(imageId)
                    .flavor(flavorId)
                    .networks(Collections.singletonList(networkId));
            if (keypair != null && keypair.trim().length() > 0) {
                sb = sb.keypairName(keypair);
            }
            Server created = os.compute().servers().boot(sb.build());
            return created != null ? MyResponse.ok(created.getId()) : MyResponse.fail("创建失败");
        } catch (Exception e){
            return MyResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/server/{id}/start")
    @ResponseBody
    public MyResponse<String> start(@PathVariable String id, HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        ActionResponse ar = os.compute().servers().action(id, Action.START);
        return ar.isSuccess() ? MyResponse.ok("ok") : MyResponse.fail(ar.getFault());
    }

    @PostMapping("/server/{id}/stop")
    @ResponseBody
    public MyResponse<String> stop(@PathVariable String id, HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        ActionResponse ar = os.compute().servers().action(id, Action.STOP);
        return ar.isSuccess() ? MyResponse.ok("ok") : MyResponse.fail(ar.getFault());
    }

    @PostMapping("/server/{id}/reboot")
    @ResponseBody
    public MyResponse<String> reboot(@PathVariable String id, @RequestParam(defaultValue = "SOFT") String type, HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        RebootType rt = "HARD".equalsIgnoreCase(type) ? RebootType.HARD : RebootType.SOFT;
        ActionResponse ar = os.compute().servers().reboot(id, rt);
        return ar.isSuccess() ? MyResponse.ok("ok") : MyResponse.fail(ar.getFault());
    }

    @DeleteMapping("/server/{id}")
    @ResponseBody
    public MyResponse<String> delete(@PathVariable String id, HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        ActionResponse ar = os.compute().servers().delete(id);
        return ar.isSuccess() ? MyResponse.ok("ok") : MyResponse.fail(ar.getFault());
    }
}
