package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.common.annotation.OperLog;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigAddDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigCredentialDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigUpdateDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssConfigService;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigListVO;
import cn.hoshiikunn.ezshop.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * OSS配置控制层
 *
 * @author Hoshiikunn 2026-12-02
 */
@Tag(name = "OSS配置管理")
@RestController
@RequestMapping("/admin/sys/oss/config")
@RequiredArgsConstructor
public class SysOssConfigController {

    private final SysOssConfigService ossConfigService;

    @GetMapping("/list")
    @Operation(summary = "配置列表")
    @RequiresPermissions("sys:oss:config:list")
    public Result<List<SysOssConfigListVO>> list() {
        List<SysOssConfigListVO> configs = ossConfigService.getOssConfigList();

        return Result.ok(configs);
    }

    @GetMapping("/{id}")
    @Operation(summary = "配置详情")
    @RequiresPermissions("sys:oss:config:info")
    public Result<SysOssConfigInfoVO> info(@PathVariable Long id) {
        SysOssConfigInfoVO config = ossConfigService.getOssConfigInfo(id);

        return Result.ok(config);
    }

    @PostMapping("/add")
    @Operation(summary = "添加配置")
    @OperLog(module = "OSS配置管理", operation = "添加配置", excludeParamNames = {"secretKey", "accessKey"})
    @RequiresPermissions("sys:oss:config:add")
    public Result<Void> add(@Valid @RequestBody SysOssConfigAddDTO dto) {
        ossConfigService.addOssConfig(dto);

        return Result.ok(null, "添加成功");
    }

    @PutMapping("/update")
    @Operation(summary = "修改配置")
    @OperLog(module = "OSS配置管理", operation = "修改配置")
    @RequiresPermissions("sys:oss:config:update")
    public Result<Void> update(@Valid @RequestBody SysOssConfigUpdateDTO dto) {
        ossConfigService.updateOssConfig(dto);

        return Result.ok(null, "修改成功");
    }

    @PutMapping("/credential")
    @Operation(summary = "更换凭证")
    @OperLog(module = "OSS配置管理", operation = "更换凭证", excludeParamNames = {"secretKey", "accessKey"})
    @RequiresPermissions("sys:oss:config:credential")
    public Result<Void> changeCredential(@Valid @RequestBody SysOssConfigCredentialDTO dto) {
        ossConfigService.changeOssConfigCredential(dto);

        return Result.ok(null, "凭证更换成功");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除配置")
    @OperLog(module = "OSS配置管理", operation = "删除配置")
    @RequiresPermissions("sys:oss:config:delete")
    public Result<Void> delete(@PathVariable Long id) {
        ossConfigService.deleteOssConfig(id);

        return Result.ok(null, "删除成功");
    }

    @PostMapping("/change/status")
    @Operation(summary = "变更配置状态")
    @OperLog(module = "OSS配置管理", operation = "变更配置状态")
    @RequiresPermissions("sys:oss:config:status")
    public Result<Void> changeStatus(@Valid @RequestBody SysOssConfigStatusDTO dto) {
        ossConfigService.changeOssConfigStatus(dto);

        return Result.ok(null, "变更成功");
    }

    @GetMapping("/check/{id}")
    @Operation(summary = "连通性测试")
    @RequiresPermissions("sys:oss:config:info")
    public Result<Void> check(@PathVariable Long id) {
        ossConfigService.checkConnectivity(id);

        return Result.ok(null, "连通性测试通过");
    }
}
