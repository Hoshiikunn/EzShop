package cn.hoshiikunn.ezshop.modules.app.controller;

import cn.hoshiikunn.ezshop.modules.app.dto.AppLoginDTO;
import cn.hoshiikunn.ezshop.modules.app.service.AppAuthService;
import cn.hoshiikunn.ezshop.modules.app.vo.AppLoginVO;
import cn.hoshiikunn.ezshop.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 前台认证控制层
 *
 * @author Hoshiikunn 2026-12-28
 */
@Tag(name = "前台认证")
@RestController
@RequestMapping("/app/auth")
@RequiredArgsConstructor
public class AppAuthController {

    private final AppAuthService appAuthService;

    @PostMapping("/login")
    @Operation(summary = "微信登录")
    public Result<AppLoginVO> login(@Validated @RequestBody AppLoginDTO dto, HttpServletRequest request) {
        AppLoginVO vo = appAuthService.login(dto.getCode(), request);

        return Result.ok(vo, "登录成功");
    }

    @PostMapping("/logout")
    @Operation(summary = "登出")
    public Result<Void> logout() {
        appAuthService.logout();

        return Result.ok(null, "已退出登录");
    }
}
