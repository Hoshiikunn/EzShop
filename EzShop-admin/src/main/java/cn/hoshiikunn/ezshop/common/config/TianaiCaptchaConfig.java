package cn.hoshiikunn.ezshop.common.config;

import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.common.constant.CommonConstant;
import cloud.tianai.captcha.resource.CrudResourceStore;
import cloud.tianai.captcha.resource.ResourceStore;
import cloud.tianai.captcha.resource.common.model.dto.Resource;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * Tianai 验证码资源配置
 *
 * @author Hoshiikunn 2026-12-31
 */
@Configuration
public class TianaiCaptchaConfig {

    private final ResourceStore resourceStore;

    public TianaiCaptchaConfig(ResourceStore resourceStore) {
        this.resourceStore = resourceStore;
    }

    /**
     *初始化默认滑块图片
     */
    @PostConstruct
    public void initDefaultSliderImage() {
        if (!(resourceStore instanceof CrudResourceStore)) {
            return;
        }

        CrudResourceStore crudResourceStore = (CrudResourceStore) resourceStore;
        List<Resource> resources = crudResourceStore
                .listResourcesByTypeAndTag(CaptchaTypeConstant.SLIDER, CommonConstant.DEFAULT_TAG);
        if (!resources.isEmpty()) {
            return;
        }

        crudResourceStore.addResource(CaptchaTypeConstant.SLIDER, new Resource(
                "classpath",
                "META-INF/cut-image/resource/1.jpg",
                CommonConstant.DEFAULT_TAG
        ));
    }
}
