package cn.hoshiikunn.ezshop.modules.app.member.controller;

import cn.hoshiikunn.ezshop.modules.app.member.dto.AppLoginDTO;
import cn.hoshiikunn.ezshop.modules.app.member.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.member.vo.AppLoginVO;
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
 * 会员认证控制层
 *
 * @author Hoshiikunn 2026-12-28
 */
@Tag(name = "会员认证")
@RestController
@RequestMapping("/app/auth")
@RequiredArgsConstructor
public class AppMemberController {

    private final AppMemberService appMemberService;

    @PostMapping("/login")
    @Operation(summary = "微信登录")
    public Result<AppLoginVO> login(@Validated @RequestBody AppLoginDTO dto, HttpServletRequest request) {
        AppLoginVO vo = appMemberService.login(dto.getCode(), request);

        return Result.ok(vo, "登录成功");
    }

    @PostMapping("/logout")
    @Operation(summary = "登出")
    public Result<Void> logout() {
        appMemberService.logout();

        return Result.ok(null, "已退出登录");
    }
}
