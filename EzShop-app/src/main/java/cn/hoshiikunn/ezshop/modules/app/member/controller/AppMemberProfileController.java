package cn.hoshiikunn.ezshop.modules.app.member.controller;

import cn.hoshiikunn.ezshop.modules.app.member.dto.AppMemberNicknameDTO;
import cn.hoshiikunn.ezshop.modules.app.member.service.AppMemberProfileService;
import cn.hoshiikunn.ezshop.modules.app.member.vo.AppMemberProfileVO;
import cn.hoshiikunn.ezshop.oss.OssUploadResult;
import cn.hoshiikunn.ezshop.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;

/**
 * 会员资料控制层
 *
 * @author Hoshiikunn 2026-12-29
 */
@Tag(name = "会员资料")
@RestController
@RequestMapping("/app/member/profile")
@RequiredArgsConstructor
public class AppMemberProfileController {

    private final AppMemberProfileService appMemberProfileService;

    @GetMapping
    @Operation(summary = "个人资料")
    public Result<AppMemberProfileVO> profile() {
        AppMemberProfileVO profile = appMemberProfileService.getProfile();

        return Result.ok(profile);
    }

    @PutMapping("/nickname")
    @Operation(summary = "修改昵称")
    public Result<Void> changeNickname(@Valid @RequestBody AppMemberNicknameDTO dto) {
        appMemberProfileService.changeNickname(dto);

        return Result.ok(null, "昵称修改成功");
    }

    @PostMapping("/avatar")
    @Operation(summary = "更换头像")
    public Result<OssUploadResult> changeAvatar(@RequestParam("file") MultipartFile file) {
        OssUploadResult result = appMemberProfileService.changeAvatar(file);

        return Result.ok(result, "头像更改成功");
    }
}
