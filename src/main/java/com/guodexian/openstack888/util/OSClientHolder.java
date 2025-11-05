package com.guodexian.openstack888.util;

import org.openstack4j.api.OSClient;
import org.openstack4j.openstack.OSFactory;

import javax.servlet.http.HttpSession;

public class OSClientHolder {
    public static final String KEY = "osclient_v3";
    public static OSClient.OSClientV3 get(HttpSession s) {
        Object o = s.getAttribute(KEY);
        if (o instanceof OSClient.OSClientV3) {
            OSClient.OSClientV3 stored = (OSClient.OSClientV3) o;
            // 重要：为当前线程恢复 OpenStack4j 会话
            return OSFactory.clientFromToken(stored.getToken());
        }
        return null;
    }
    public static void set(HttpSession s, OSClient.OSClientV3 os) {
        s.setAttribute(KEY, os);
    }
    public static void clear(HttpSession s) {
        s.removeAttribute(KEY);
    }
}
