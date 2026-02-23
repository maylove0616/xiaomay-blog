package com.xiaomay.blog.content.settings.api;

import com.xiaomay.blog.content.security.SecurityUserPrincipal;
import com.xiaomay.blog.content.settings.api.dto.SiteSettingsResponse;
import com.xiaomay.blog.content.settings.api.dto.UpdateSiteSettingsRequest;
import com.xiaomay.blog.content.settings.service.SiteSettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SiteSettingsController {

    private final SiteSettingsService service;

    public SiteSettingsController(SiteSettingsService service) {
        this.service = service;
    }

    @GetMapping
    public SiteSettingsResponse get() {
        return service.get();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('perm:settings:manage')")
    public SiteSettingsResponse update(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @Valid @RequestBody UpdateSiteSettingsRequest request
    ) {
        return service.update(request, principal == null ? null : principal.userId());
    }
}
