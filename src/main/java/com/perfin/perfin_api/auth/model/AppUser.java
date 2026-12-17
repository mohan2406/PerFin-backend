package com.perfin.perfin_api.auth.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
public class AppUser {
    private UUID appUserId;
    private String name;
    private String email;
    private String passwordHash;
    private Instant createdAt;
    private Instant modifiedAt;
}
