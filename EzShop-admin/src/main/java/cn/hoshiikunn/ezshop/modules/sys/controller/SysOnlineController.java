package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.common.annotation.OperLog;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOnlineService;
import cn.hoshiikunn.ezshop.modules.sys.vo.online.SysOnlineUserVO;
import cn.hoshiikunn.ezshop.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 在线会话 控制层
 *
 * @author Hoshiikunn 2026-12-26
 */
@Tag(name = "在线会话")
@RestController
@RequestMapping("/admin/sys/online")
@RequiredArgsConstructor
public class SysOnlineController {

    private final SysOnlineService onlineService;

    @GetMapping("/list")
    @Operation(summary = "在线会话列表")
    @RequiresPermissions("sys:online:list")
    public Result<List<SysOnlineUserVO>> list() {
        List<SysOnlineUserVO> onlineUsers = onlineService.listOnline();

        return Result.ok(onlineUsers);
    }

    @PostMapping("/kick")
    @Operation(summary = "强制下线")
    @RequiresPermissions("sys:online:kick")
    @OperLog(module = "在线会话", operation = "强制下线")
    public Result<Void> kick(@RequestBody Long userId) {
        onlineService.kick(userId);
        return Result.ok();
    }
}
