package cn.hoshiikunn.ezshop.common.config;

import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.common.constant.CommonConstant;
import cloud.tianai.captcha.spring.plugins.RedisResourceStore;
import cloud.tianai.captcha.resource.ResourceStore;
import cloud.tianai.captcha.resource.common.model.dto.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Tianai 验证码资源配置
 *
 * @author Hoshiikunn 2026-12-31
 */
@Slf4j
@Configuration
public class TianaiCaptchaConfig {

    private static final String[] BACKGROUND_PATTERNS = {
            "classpath*:captcha/background/*.jpg",
            "classpath*:captcha/background/*.jpeg",
            "classpath*:captcha/background/*.png",
    };

    private final ResourceStore resourceStore;
    private final ResourcePatternResolver resourcePatternResolver;

    public TianaiCaptchaConfig(ResourceStore resourceStore,
                               ResourcePatternResolver resourcePatternResolver) {
        this.resourceStore = resourceStore;
        this.resourcePatternResolver = resourcePatternResolver;
    }

    /**
     * 初始化滑块背景图
     */
    @PostConstruct
    public void initSliderImages() throws IOException {
        if (!(resourceStore instanceof RedisResourceStore)) {
            return;
        }

        List<Resource> resources = listBackgroundImages();
        if (resources.isEmpty()) {
            log.warn("未发现验证码背景图，保留 Redis 中的现有资源");
            return;
        }

        ((RedisResourceStore) resourceStore).setResources(
                CaptchaTypeConstant.SLIDER,
                CommonConstant.DEFAULT_TAG,
                resources
        );
    }

    /**
     * 列出背景图片
     *
     * @return 背景图片列表
     */
    private List<Resource> listBackgroundImages() throws IOException {
        Map<String, Resource> images = new LinkedHashMap<>();
        for (String pattern : BACKGROUND_PATTERNS) {
            Arrays.stream(resourcePatternResolver.getResources(pattern))
                    .filter(org.springframework.core.io.Resource::isReadable)
                    .forEach(source -> {
                        String filename = source.getFilename();
                        if (filename == null) {
                            return;
                        }
                        images.put(filename, new Resource(
                                "classpath",
                                "captcha/background/" + filename,
                                CommonConstant.DEFAULT_TAG
                        ));
                    });
        }

        return images.values().stream()
                .sorted(Comparator.comparing(Resource::getData))
                .collect(Collectors.toList());
    }
}
