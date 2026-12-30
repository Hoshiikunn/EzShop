package cn.hoshiikunn.ezshop.modules.app.controller;

import cn.hoshiikunn.ezshop.modules.app.dto.AppMemberNicknameDTO;
import cn.hoshiikunn.ezshop.modules.app.service.AppProfileService;
import cn.hoshiikunn.ezshop.modules.app.vo.AppMemberProfileVO;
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
 * 个人中心控制层
 *
 * @author Hoshiikunn 2026-12-29
 */
@Tag(name = "个人中心")
@RestController
@RequestMapping("/app/profile")
@RequiredArgsConstructor
public class AppProfileController {

    private final AppProfileService appProfileService;

    @GetMapping
    @Operation(summary = "个人资料")
    public Result<AppMemberProfileVO> profile() {
        AppMemberProfileVO profile = appProfileService.getProfile();

        return Result.ok(profile);
    }

    @PutMapping("/nickname")
    @Operation(summary = "修改昵称")
    public Result<Void> changeNickname(@Valid @RequestBody AppMemberNicknameDTO dto) {
        appProfileService.changeNickname(dto);

        return Result.ok(null, "昵称修改成功");
    }

    @PostMapping("/avatar")
    @Operation(summary = "更换头像")
    public Result<OssUploadResult> changeAvatar(@RequestParam("file") MultipartFile file) {
        OssUploadResult result = appProfileService.changeAvatar(file);

        return Result.ok(result, "头像更改成功");
    }
}
