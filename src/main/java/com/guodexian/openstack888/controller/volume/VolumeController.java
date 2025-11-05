package com.guodexian.openstack888.controller.volume;

import com.guodexian.openstack888.controller.catalog.dto.MyResponse;
import com.guodexian.openstack888.util.OSClientHolder;
import org.openstack4j.api.Builders;
import org.openstack4j.api.OSClient;
import org.openstack4j.model.common.ActionResponse;
import org.openstack4j.model.storage.block.Volume;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/volume")
public class VolumeController {

    @GetMapping
    public String index(HttpSession session){
        return OSClientHolder.get(session) == null ? "redirect:/auth/login" : "volume/index";
    }

    @GetMapping(value = "/list", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<List<VolumeDTO>> list(HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        List<? extends Volume> list = os.blockStorage().volumes().list();
        List<VolumeDTO> dtos = list.stream().map(VolumeDTO::from).collect(Collectors.toList());
        return MyResponse.ok(dtos, dtos.size());
    }

    @PostMapping(value = "/create", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public MyResponse<String> create(@RequestParam String name, @RequestParam int size, HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        if (!StringUtils.hasText(name) || size <= 0) return MyResponse.fail("参数不合法");
        Volume v = os.blockStorage().volumes().create(
                Builders.volume().name(name).size(size).build());
        return v != null ? MyResponse.ok(v.getId()) : MyResponse.fail("创建失败");
    }

    @DeleteMapping("/{id}")
    @ResponseBody
    public MyResponse<String> delete(@PathVariable String id, HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        ActionResponse ar = os.blockStorage().volumes().delete(id);
        return ar.isSuccess() ? MyResponse.ok("ok") : MyResponse.fail(ar.getFault());
    }
}
