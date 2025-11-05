package com.guodexian.openstack888.controller.catalog.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MyResponse<T> {
    private int code;
    private String msg;
    private long count;
    private T data;

    public static <T> MyResponse<T> ok(T data, long count) {
        return new MyResponse<>(0, null, count, data);
    }

    public static <T> MyResponse<T> ok(T data) {
        return new MyResponse<>(0, null, 0, data);
    }

    public static <T> MyResponse<T> fail(String msg) {
        return new MyResponse<>(-1, msg, 0, null);
    }
}

