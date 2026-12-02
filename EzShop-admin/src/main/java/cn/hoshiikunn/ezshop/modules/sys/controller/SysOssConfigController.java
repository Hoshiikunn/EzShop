package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.modules.sys.service.SysOssConfigService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssConfigVO;
import cn.hoshiikunn.ezshop.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * OSS配置控制层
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
    public Result<List<SysOssConfigVO>> list() {
        List<SysOssConfigVO> configs = ossConfigService.getOssConfigList();

        return Result.ok(configs);
    }

    @GetMapping("/{id}")
    @Operation(summary = "配置详情")
    @RequiresPermissions("sys:oss:config:info")
    public Result<SysOssConfigVO> info(@PathVariable Long id) {
        SysOssConfigVO config = ossConfigService.getOssConfigInfo(id);

        return Result.ok(config);
    }
}
