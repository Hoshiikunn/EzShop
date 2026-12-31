package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysCaptchaCheckDTO;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.SysCaptchaTokenVO;
import cloud.tianai.captcha.application.vo.ImageCaptchaVO;

/**
 * 后台拼图验证码业务接口
 *
 * @author Hoshiikunn 2026-12-31
 */
public interface SysCaptchaService {

    /**
     * 生成拼图验证码
     *
     * @return 验证码展示数据
     */
    ImageCaptchaVO generate();

    /**
     * 校验拼图验证码
     *
     * @param dto      校验参数
     * @param clientIp 客户端IP
     * @return 一次性登录验证令牌
     */
    SysCaptchaTokenVO verify(SysCaptchaCheckDTO dto, String clientIp);

    /**
     * 消费登录验证令牌
     *
     * @param token    登录验证令牌
     * @param clientIp 客户端IP
     */
    void consumeLoginToken(String token, String clientIp);
}
