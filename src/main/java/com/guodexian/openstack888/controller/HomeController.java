package com.guodexian.openstack888.controller;

import com.guodexian.openstack888.util.OSClientHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpSession;

@Controller
public class HomeController {
    @GetMapping("/")
    public String index(HttpSession session) {
        return OSClientHolder.get(session) == null ? "redirect:/auth/login" : "redirect:/catalog/list";
    }
}
