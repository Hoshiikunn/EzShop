package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.modules.sys.service.SysDashboardService;
import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.SysDashboardVO;
import cn.hoshiikunn.ezshop.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 仪表盘 控制层
 *
 * @author Hoshiikunn 2026-12-26
 */
@Tag(name = "仪表盘")
@RestController
@RequestMapping("/admin/dashboard")
@RequiredArgsConstructor
public class SysDashboardController {

    private final SysDashboardService dashboardService;

    @GetMapping("/stats")
    @Operation(summary = "统计概览")
    @RequiresPermissions("sys:dashboard:query")
    public Result<SysDashboardVO> stats() {
        SysDashboardVO stats = dashboardService.getStats();

        return Result.ok(stats);
    }
}
