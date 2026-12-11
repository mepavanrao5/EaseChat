
package com.pavan.easechat.dto;

public class UserSearchResponse {

    private Long id;
    private String username;

    public UserSearchResponse(Long id, String username) {
        this.id = id;
        this.username = username;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }
}
