package com.guodexian.openstack888.controller.catalog;

import com.guodexian.openstack888.controller.catalog.dto.MyResponse;
import com.guodexian.openstack888.util.OSClientHolder;
import org.openstack4j.api.OSClient;
import org.openstack4j.model.identity.v3.Service;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/catalog")
public class CatalogController {

    @GetMapping("/ping")
    @ResponseBody
    public String ping() {
        return "pong";
    }

    /** 返回页面 */
    @GetMapping("/list")
    public String listPage(HttpSession session) {
        if (OSClientHolder.get(session) == null) {
            return "redirect:/auth/login";
        }
        return "catalog/list";
    }

    /** Layui 表格数据接口 */
    @GetMapping(value = "/list.json", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<List<ServiceDTO>> list(HttpSession session, HttpServletResponse response,
                                             @RequestParam(value = "keyword", required = false) String keyword) throws IOException {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) {
            return MyResponse.fail("未登录，请先认证");
        }
        try {
            List<? extends Service> catalog = os.getToken().getCatalog();
            List<ServiceDTO> dtoList = catalog.stream()
                    .map(ServiceDTO::from)
                    .filter(d -> {
                        if (keyword == null || keyword.trim().isEmpty()) return true;
                        String kw = keyword.trim().toLowerCase();
                        String n = d.getName() == null ? "" : d.getName().toLowerCase();
                        String t = d.getType() == null ? "" : d.getType().toLowerCase();
                        boolean inUrls = false;
                        if (d.getAllUrls() != null) {
                            for (String u : d.getAllUrls()) {
                                if (u != null && u.toLowerCase().contains(kw)) { inUrls = true; break; }
                            }
                        }
                        return n.contains(kw) || t.contains(kw) || inUrls;
                    })
                    .sorted((a, b) -> {
                        String n1 = a.getName() == null ? "" : a.getName();
                        String n2 = b.getName() == null ? "" : b.getName();
                        return n1.compareToIgnoreCase(n2);
                    })
                    .collect(Collectors.toList());
            return MyResponse.ok(dtoList, dtoList.size());
        } catch (Exception e) {
            e.printStackTrace();
            return MyResponse.fail("获取目录失败: " + e.getMessage());
        }
    }

    /** 全局异常处理 */
    @ExceptionHandler(Exception.class)
    @ResponseBody
    public MyResponse<List<ServiceDTO>> handleException(Exception e) {
        e.printStackTrace();
        return MyResponse.fail("服务器异常: " + e.getMessage());
    }
}
