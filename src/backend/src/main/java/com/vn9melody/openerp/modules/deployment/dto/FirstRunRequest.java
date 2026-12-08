package com.vn9melody.openerp.modules.deployment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** DES-API-S20-001 §3.2 request body (snake_case wire names). */
public class FirstRunRequest {

    @NotBlank
    @Size(min = 2, max = 200)
    @JsonProperty("company_name")
    public String companyName;

    @NotBlank
    @Size(min = 2, max = 80)
    @Pattern(regexp = "^[a-z0-9][a-z0-9-]{0,78}[a-z0-9]$")
    @JsonProperty("company_slug")
    public String companySlug;

    @NotBlank
    @Email
    @Size(max = 320)
    @JsonProperty("admin_email")
    public String adminEmail;

    @NotBlank
    @Size(min = 2, max = 200)
    @JsonProperty("admin_full_name")
    public String adminFullName;

    @NotBlank
    @Size(min = 12, max = 64)
    @JsonProperty("admin_password")
    public String adminPassword;

    @JsonProperty("setup_token")
    public String setupToken;
}
