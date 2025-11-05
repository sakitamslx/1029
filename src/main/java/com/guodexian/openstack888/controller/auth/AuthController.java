package com.guodexian.openstack888.controller.auth;

import com.guodexian.openstack888.config.OpenstackProps;
import com.guodexian.openstack888.util.OSClientHolder;
import org.openstack4j.api.OSClient;
import org.openstack4j.model.common.Identifier;
import org.openstack4j.openstack.OSFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpSession;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final OpenstackProps props;

    public AuthController(OpenstackProps props) {
        this.props = props;
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("endpoint", props.getEndpoint());
        model.addAttribute("domain", props.getDomain());
        model.addAttribute("project", props.getProject());
        model.addAttribute("username", props.getUsername());
        return "auth/login";
    }

    @PostMapping("/doLogin")
    public String doLogin(@RequestParam String endpoint,
                          @RequestParam String username,
                          @RequestParam String password,
                          @RequestParam String domain,
                          @RequestParam String project,
                          HttpSession session,
                          Model model) {
        try {
            OSClient.OSClientV3 os = OSFactory.builderV3()
                    .endpoint(endpoint)
                    .credentials(username, password, Identifier.byName(domain))
                    .scopeToProject(Identifier.byName(project), Identifier.byName(domain))
                    .authenticate();
            OSClientHolder.set(session, os);
            return "redirect:/catalog/list";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("endpoint", endpoint);
            model.addAttribute("domain", domain);
            model.addAttribute("project", project);
            model.addAttribute("username", username);
            return "auth/login";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        OSClientHolder.clear(session);
        return "redirect:/auth/login";
    }
}
