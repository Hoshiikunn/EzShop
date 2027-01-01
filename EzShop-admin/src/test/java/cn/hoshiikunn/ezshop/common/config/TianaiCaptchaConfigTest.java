package cn.hoshiikunn.ezshop.common.config;

import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.common.constant.CommonConstant;
import cloud.tianai.captcha.spring.plugins.RedisResourceStore;
import cloud.tianai.captcha.resource.common.model.dto.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.io.AbstractResource;
import org.springframework.core.io.support.ResourcePatternResolver;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tianai 验证码背景图初始化 测试
 *
 * @author Hoshiikunn 2027-01-01
 */
@DisplayName("Tianai 验证码背景图初始化")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class TianaiCaptchaConfigTest {

    @Mock
    private RedisResourceStore resourceStore;

    @Mock
    private ResourcePatternResolver resourcePatternResolver;

    private TianaiCaptchaConfig captchaConfig;

    @BeforeEach
    void setUp() {
        captchaConfig = new TianaiCaptchaConfig(resourceStore, resourcePatternResolver);
    }

    @Test
    @DisplayName("启动时用目录中的背景图替换滑块资源")
    void replacesSliderImagesWithFolderImages() throws Exception {
        org.springframework.core.io.Resource[] sources = {
                image("03.jpg"),
                image("01.jpg"),
                image("02.jpg"),
        };
        when(resourcePatternResolver.getResources(anyString())).thenReturn(sources);

        captchaConfig.initSliderImages();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Resource>> captor = ArgumentCaptor.forClass((Class<List<Resource>>) (Class<?>) List.class);
        verify(resourceStore).setResources(
                eq(CaptchaTypeConstant.SLIDER),
                eq(CommonConstant.DEFAULT_TAG),
                captor.capture()
        );

        assertEquals(Arrays.asList(
                "captcha/background/01.jpg",
                "captcha/background/02.jpg",
                "captcha/background/03.jpg"
        ), captor.getValue().stream().map(Resource::getData).collect(Collectors.toList()));
    }

    @Test
    @DisplayName("目录中没有背景图时保留现有资源")
    void keepsExistingImagesWhenFolderEmpty() throws Exception {
        when(resourcePatternResolver.getResources(anyString())).thenReturn(new org.springframework.core.io.Resource[0]);

        captchaConfig.initSliderImages();

        verify(resourceStore, never()).setResources(
                eq(CaptchaTypeConstant.SLIDER),
                eq(CommonConstant.DEFAULT_TAG),
                anyList()
        );
    }

    private org.springframework.core.io.Resource image(String filename) {
        return new org.springframework.core.io.AbstractResource() {
            @Override
            public String getFilename() {
                return filename;
            }

            @Override
            public String getDescription() {
                return filename;
            }

            @Override
            public InputStream getInputStream() {
                return new ByteArrayInputStream(new byte[0]);
            }

            @Override
            public boolean isReadable() {
                return true;
            }
        };
    }
}
