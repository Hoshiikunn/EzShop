package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysCaptchaCheckDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.SysCaptchaService;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.SysCaptchaTokenVO;
import cn.hoshiikunn.ezshop.result.Result;
import cn.hoshiikunn.ezshop.utils.IpUtils;
import cloud.tianai.captcha.application.vo.ImageCaptchaVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/**
 * 后台拼图验证码控制层
 *
 * @author Hoshiikunn 2026-12-31
 */
@Tag(name = "系统认证")
@RestController
@RequestMapping("/admin/auth/captcha")
@RequiredArgsConstructor
public class SysCaptchaController {

    private final SysCaptchaService captchaService;

    @PostMapping("/generate")
    @Operation(summary = "生成拼图验证码")
    public Result<ImageCaptchaVO> generate() {
        ImageCaptchaVO imageCaptcha = captchaService.generate();

        return Result.ok(imageCaptcha);
    }

    @PostMapping("/check")
    @Operation(summary = "校验拼图验证码")
    public Result<SysCaptchaTokenVO> check(@Valid @RequestBody SysCaptchaCheckDTO dto,
                                           HttpServletRequest request) {
        SysCaptchaTokenVO token = captchaService.verify(dto, IpUtils.getClientIp(request));

        return Result.ok(token);
    }
}
