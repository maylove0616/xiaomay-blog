package com.xiaomay.blog.content.settings.service;

import com.xiaomay.blog.content.settings.api.dto.SiteSettingsResponse;
import com.xiaomay.blog.content.settings.api.dto.UpdateSiteSettingsRequest;
import com.xiaomay.blog.content.settings.domain.SiteSettingsEntity;
import com.xiaomay.blog.content.settings.repository.SiteSettingsRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SiteSettingsServiceImpl implements SiteSettingsService {

    private static final String KEY_BLOG_NAME = "blogName";
    private static final String KEY_BLOG_SUBTITLE = "blogSubtitle";
    private static final String KEY_NOTICE = "notice";
    private static final String KEY_OPEN_REGISTER = "openRegister";
    private static final String KEY_ALLOW_COMMENT = "allowComment";
    private static final String KEY_HOME_PAGE_SIZE = "homePageSize";
    private static final String KEY_SHOW_FOOTER_CARD = "showFooterCard";

    private static final int DEFAULT_HOME_PAGE_SIZE = 12;

    private final SiteSettingsRepository repository;

    public SiteSettingsServiceImpl(SiteSettingsRepository repository) {
        this.repository = repository;
    }

    @Override
    public SiteSettingsResponse get() {
        Map<String, String> settings = loadAsMap();
        return toResponse(settings);
    }

    @Override
    public SiteSettingsResponse update(UpdateSiteSettingsRequest request, Long operatorId) {
        int homePageSize = request.homePageSize();
        if (homePageSize != 12 && homePageSize != 24 && homePageSize != 36) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "homePageSize must be 12, 24 or 36");
        }

        repository.upsert(KEY_BLOG_NAME, request.blogName().trim(), operatorId);
        repository.upsert(KEY_BLOG_SUBTITLE, request.blogSubtitle().trim(), operatorId);
        repository.upsert(KEY_NOTICE, request.notice() == null ? "" : request.notice().trim(), operatorId);
        repository.upsert(KEY_OPEN_REGISTER, String.valueOf(request.openRegister()), operatorId);
        repository.upsert(KEY_ALLOW_COMMENT, String.valueOf(request.allowComment()), operatorId);
        repository.upsert(KEY_HOME_PAGE_SIZE, String.valueOf(homePageSize), operatorId);
        repository.upsert(KEY_SHOW_FOOTER_CARD, String.valueOf(request.showFooterCard()), operatorId);
        return get();
    }

    private Map<String, String> loadAsMap() {
        List<SiteSettingsEntity> all = repository.findAll();
        Map<String, String> map = new HashMap<>();
        for (SiteSettingsEntity item : all) {
            map.put(item.settingKey(), item.settingValue());
        }
        return map;
    }

    private SiteSettingsResponse toResponse(Map<String, String> map) {
        String blogName = notBlankOrDefault(map.get(KEY_BLOG_NAME), "XIAOMAY BLOG");
        String blogSubtitle = notBlankOrDefault(map.get(KEY_BLOG_SUBTITLE), "内容与社区并行的个人博客");
        String notice = map.getOrDefault(KEY_NOTICE, "欢迎来到小May博客");
        boolean openRegister = parseBooleanOrDefault(map.get(KEY_OPEN_REGISTER), true);
        boolean allowComment = parseBooleanOrDefault(map.get(KEY_ALLOW_COMMENT), true);
        int homePageSize = parseHomePageSizeOrDefault(map.get(KEY_HOME_PAGE_SIZE), DEFAULT_HOME_PAGE_SIZE);
        boolean showFooterCard = parseBooleanOrDefault(map.get(KEY_SHOW_FOOTER_CARD), true);
        return new SiteSettingsResponse(blogName, blogSubtitle, notice, openRegister, allowComment, homePageSize, showFooterCard);
    }

    private String notBlankOrDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value;
    }

    private boolean parseBooleanOrDefault(String value, boolean defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }

    private int parseHomePageSizeOrDefault(String value, int defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed == 12 || parsed == 24 || parsed == 36) {
                return parsed;
            }
            return defaultValue;
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }
}
