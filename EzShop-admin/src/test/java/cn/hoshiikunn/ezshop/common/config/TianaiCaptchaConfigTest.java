package cn.hoshiikunn.ezshop.common.config;

import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.common.constant.CommonConstant;
import cloud.tianai.captcha.resource.CrudResourceStore;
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

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Tianai 验证码资源初始化 测试
 *
 * @author Hoshiikunn 2026-12-31
 */
@DisplayName("Tianai 验证码资源初始化")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class TianaiCaptchaConfigTest {

    @Mock
    private CrudResourceStore resourceStore;

    private TianaiCaptchaConfig captchaConfig;

    @BeforeEach
    void setUp() {
        captchaConfig = new TianaiCaptchaConfig(resourceStore);
    }

    @Test
    @DisplayName("缺少背景图时注册默认滑块背景图")
    void registersDefaultSliderImageWhenMissing() {
        when(resourceStore.listResourcesByTypeAndTag(CaptchaTypeConstant.SLIDER, CommonConstant.DEFAULT_TAG))
                .thenReturn(Collections.emptyList());

        captchaConfig.initDefaultSliderImage();

        ArgumentCaptor<Resource> resourceCaptor = ArgumentCaptor.forClass(Resource.class);
        verify(resourceStore).addResource(org.mockito.ArgumentMatchers.eq(CaptchaTypeConstant.SLIDER), resourceCaptor.capture());
        assertEquals("META-INF/cut-image/resource/1.jpg", resourceCaptor.getValue().getData());
    }

    @Test
    @DisplayName("已有背景图时不重复注册")
    void skipsRegistrationWhenImageExists() {
        Resource existing = new Resource("classpath", "META-INF/cut-image/resource/1.jpg", CommonConstant.DEFAULT_TAG);
        List<Resource> resources = Collections.singletonList(existing);
        when(resourceStore.listResourcesByTypeAndTag(CaptchaTypeConstant.SLIDER, CommonConstant.DEFAULT_TAG))
                .thenReturn(resources);

        captchaConfig.initDefaultSliderImage();

        verifyNoMoreInteractions(resourceStore);
    }
}
