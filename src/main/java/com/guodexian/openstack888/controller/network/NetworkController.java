package com.guodexian.openstack888.controller.network;

import com.guodexian.openstack888.controller.catalog.dto.MyResponse;
import com.guodexian.openstack888.util.OSClientHolder;
import org.openstack4j.api.OSClient;
import org.openstack4j.model.network.Network;
import org.openstack4j.model.network.Subnet;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpSession;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/network")
public class NetworkController {

    @GetMapping
    public String index(HttpSession session){
        return OSClientHolder.get(session) == null ? "redirect:/auth/login" : "network/index";
    }

    @GetMapping(value = "/list", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<List<NetworkDTO>> list(HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        List<? extends Network> nets = os.networking().network().list();
        List<? extends Subnet> subs = os.networking().subnet().list();
        Map<String, List<Subnet>> byNet = subs.stream().collect(Collectors.groupingBy(Subnet::getNetworkId));
        List<NetworkDTO> dtos = nets.stream().map(n -> NetworkDTO.from(n, byNet.get(n.getId()))).collect(Collectors.toList());
        return MyResponse.ok(dtos, dtos.size());
    }
}
