package com.xiaomay.blog.content.settings.service;

import com.xiaomay.blog.content.settings.api.dto.SiteSettingsResponse;
import com.xiaomay.blog.content.settings.api.dto.UpdateSiteSettingsRequest;

public interface SiteSettingsService {

    SiteSettingsResponse get();

    SiteSettingsResponse update(UpdateSiteSettingsRequest request, Long operatorId);
}
