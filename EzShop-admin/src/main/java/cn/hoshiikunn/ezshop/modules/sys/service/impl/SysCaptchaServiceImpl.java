package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.common.result.AdminResultCode;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysCaptchaCheckDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.SysCaptchaService;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.SysCaptchaTokenVO;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.application.vo.ImageCaptchaVO;
import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.common.response.ApiResponse;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 拼图验证码业务实现类
 *
 * @author Hoshiikunn 2026-12-31
 */
@Service
@RequiredArgsConstructor
public class SysCaptchaServiceImpl implements SysCaptchaService {

    private static final String LOGIN_TOKEN_KEY_PREFIX = "auth:admin:captcha:login:";
    private static final Duration LOGIN_TOKEN_EXPIRE = Duration.ofMinutes(2);

    private final ImageCaptchaApplication captchaApplication;
    private final RedisUtils redisUtils;

    @Override
    public ImageCaptchaVO generate() {
        ApiResponse<ImageCaptchaVO> response = captchaApplication.generateCaptcha(CaptchaTypeConstant.SLIDER);
        if (!response.isSuccess() || response.getData() == null) {
            throw new BusinessException(AdminResultCode.CAPTCHA_GENERATE_FAILED);
        }
        return response.getData();
    }

    @Override
    public SysCaptchaTokenVO verify(SysCaptchaCheckDTO dto, String clientIp) {
        ApiResponse<?> response = captchaApplication.matching(dto.getId(), dto.getData());
        if (!response.isSuccess()) {
            throw new BusinessException(AdminResultCode.CAPTCHA_INVALID);
        }

        String token = IdUtil.fastSimpleUUID();
        redisUtils.setString(LOGIN_TOKEN_KEY_PREFIX + token, clientIp, LOGIN_TOKEN_EXPIRE);
        return new SysCaptchaTokenVO(token);
    }

    @Override
    public void consumeLoginToken(String token, String clientIp) {
        if (StrUtil.isBlank(token)) {
            throw new BusinessException(AdminResultCode.CAPTCHA_REQUIRED);
        }

        String key = LOGIN_TOKEN_KEY_PREFIX + token;
        String boundIp = redisUtils.getString(key);
        redisUtils.deleteString(key);
        if (!StrUtil.equals(clientIp, boundIp)) {
            throw new BusinessException(AdminResultCode.CAPTCHA_INVALID);
        }
    }
}
