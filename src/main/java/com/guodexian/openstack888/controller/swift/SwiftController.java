package com.guodexian.openstack888.controller.swift;

import com.guodexian.openstack888.controller.catalog.dto.MyResponse;
import com.guodexian.openstack888.util.OSClientHolder;
import org.openstack4j.api.OSClient;
import org.openstack4j.model.common.ActionResponse;
import org.openstack4j.model.common.DLPayload;
import org.openstack4j.model.storage.object.SwiftContainer;
import org.openstack4j.model.storage.object.SwiftObject;
import org.openstack4j.model.common.payloads.InputStreamPayload;
import org.openstack4j.model.storage.object.options.ObjectListOptions;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/swift")
public class SwiftController {

    @GetMapping
    public String index(HttpSession session, Model model) {
        if (OSClientHolder.get(session) == null) return "redirect:/auth/login";
        return "swift/index";
    }

    @GetMapping(value = "/containers", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<List<String>> listContainers(HttpSession session) {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        List<String> names = os.objectStorage().containers().list().stream()
                .map(SwiftContainer::getName)
                .filter(StringUtils::hasText)
                .sorted(String::compareToIgnoreCase)
                .collect(Collectors.toList());
        return MyResponse.ok(names, names.size());
    }

    @PostMapping(value = "/containers", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public MyResponse<String> createContainer(@RequestParam String name, HttpSession session) {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        if (!StringUtils.hasText(name)) return MyResponse.fail("容器名不能为空");
        ActionResponse resp = os.objectStorage().containers().create(name);
        if (resp.isSuccess()) return MyResponse.ok(name);
        return MyResponse.fail("创建失败: " + resp.getFault());
    }

    @GetMapping(value = "/objects", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<List<String>> listObjects(@RequestParam String container, HttpSession session) {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        List<String> objs = os.objectStorage().objects().list(container).stream()
                .map(SwiftObject::getName)
                .sorted(String::compareToIgnoreCase)
                .collect(Collectors.toList());
        return MyResponse.ok(objs, objs.size());
    }

    @GetMapping(value = "/objects.detail", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public MyResponse<List<SwiftObjectDTO>> listObjectsDetail(@RequestParam String container,
                                                              @RequestParam(required = false) String prefix,
                                                              HttpSession session){
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        try {
            ObjectListOptions opts = ObjectListOptions.create();
            if (StringUtils.hasText(prefix)) {
                // 使用前缀过滤，前端根据名称计算伪目录
                opts.startsWith(prefix);
            }
            List<? extends SwiftObject> list = StringUtils.hasText(prefix)
                    ? os.objectStorage().objects().list(container, opts)
                    : os.objectStorage().objects().list(container);
            List<SwiftObjectDTO> dtos = list.stream().map(o -> {
                SwiftObjectDTO d = new SwiftObjectDTO();
                d.setName(o.getName());
                try { d.setSizeBytes(o.getSizeInBytes()); } catch (Throwable ignore) {}
                try { d.setLastModified(o.getLastModified()); } catch (Throwable ignore) {}
                return d;
            }).sorted((a,b)-> a.getName().compareToIgnoreCase(b.getName())).collect(Collectors.toList());
            return MyResponse.ok(dtos, dtos.size());
        } catch (Exception e){
            return MyResponse.fail("获取对象失败: "+ e.getMessage());
        }
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseBody
    public MyResponse<String> upload(@RequestParam String container,
                                     @RequestParam(value = "prefix", required = false) String prefix,
                                     @RequestParam("file") MultipartFile file,
                                     HttpSession session) {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        if (file == null || file.isEmpty()) return MyResponse.fail("文件为空");
        try {
            String name = file.getOriginalFilename();
            if (!StringUtils.hasText(name)) name = "unnamed";
            if (StringUtils.hasText(prefix)) {
                String p = prefix;
                if (!p.endsWith("/")) p = p + "/";
                if (name.startsWith(p)) {
                    // already contains prefix
                } else {
                    name = p + name;
                }
            }
            try (InputStream in = file.getInputStream()) {
                String etag = os.objectStorage().objects().put(container, name, new InputStreamPayload(in));
                return MyResponse.ok(etag);
            }
        } catch (Exception e) {
            return MyResponse.fail("上传失败: " + e.getMessage());
        }
    }

    @GetMapping("/download")
    public void download(@RequestParam String container,
                         @RequestParam String object,
                         HttpSession session,
                         HttpServletResponse response) {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) {
            response.setStatus(401);
            return;
        }
        try {
            DLPayload dl = os.objectStorage().objects().download(container, object);
            response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode(object, StandardCharsets.UTF_8.name()));
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            try (InputStream in = dl.getInputStream(); OutputStream out = response.getOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
                out.flush();
            }
        } catch (Exception e) {
            response.setStatus(500);
        }
    }

    @DeleteMapping(value = "/object")
    @ResponseBody
    public MyResponse<String> deleteObject(@RequestParam String container,
                                           @RequestParam String object,
                                           HttpSession session) {
        OSClient.OSClientV3 os = OSClientHolder.get(session);
        if (os == null) return MyResponse.fail("未登录");
        ActionResponse ar = os.objectStorage().objects().delete(container, object);
        if (ar.isSuccess()) return MyResponse.ok("ok");
        return MyResponse.fail(ar.getFault());
    }
}
