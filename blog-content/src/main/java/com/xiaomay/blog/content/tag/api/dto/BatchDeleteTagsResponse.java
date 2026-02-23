package com.xiaomay.blog.content.tag.api.dto;

import java.util.List;

public record BatchDeleteTagsResponse(
        int deleted,
        int blocked,
        List<Long> blockedIds
) {
}
