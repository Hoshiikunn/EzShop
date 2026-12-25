package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.common.annotation.OperLog;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRoleDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRolePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRoleStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleService;
import cn.hoshiikunn.ezshop.modules.sys.vo.role.SysRoleInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.role.SysRoleListVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.role.SysRolePageVO;
import cn.hoshiikunn.ezshop.result.Result;
import cn.hoshiikunn.ezshop.validation.group.AddGroup;
import cn.hoshiikunn.ezshop.validation.group.UpdateGroup;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springdoc.api.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 角色控制层
 *
 * @author Hoshiikunn 2026-11-08
 */
@Tag(name = "角色管理")
@RestController
@RequestMapping("/admin/sys/role")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService roleService;

    @GetMapping("/page")
    @Operation(summary = "分页条件查询")
    @RequiresPermissions("sys:role:query")
    public Result<Page<SysRolePageVO>> page(@Validated @ParameterObject SysRolePageDTO dto) {
        Page<SysRolePageVO> rolePage = roleService.pageRole(dto);

        return Result.ok(rolePage);
    }

    @GetMapping("/{id}")
    @Operation(summary = "角色详情")
    @RequiresPermissions("sys:role:info")
    public Result<SysRoleInfoVO> info(@PathVariable Long id) {
        SysRoleInfoVO roleInfo = roleService.getRoleInfo(id);

        return Result.ok(roleInfo);
    }

    @GetMapping("/list")
    @Operation(summary = "角色列表")
    @RequiresPermissions("sys:role:list")
    public Result<List<SysRoleListVO>> list() {
        List<SysRoleListVO> roles = roleService.getRoleList();

        return Result.ok(roles);
    }

    @PostMapping("/add")
    @Operation(summary = "添加角色")
    @OperLog(module = "角色管理", operation = "添加角色")
    @RequiresPermissions("sys:role:add")
    public Result<Void> add(@Validated(AddGroup.class) @RequestBody SysRoleDTO dto) {
        roleService.addRole(dto);

        return Result.ok(null, "添加成功");
    }

    @PutMapping("/update")
    @Operation(summary = "修改角色")
    @OperLog(module = "角色管理", operation = "修改角色")
    @RequiresPermissions("sys:role:update")
    public Result<Void> update(@Validated(UpdateGroup.class) @RequestBody SysRoleDTO dto) {
        roleService.updateRole(dto);

        return Result.ok(null, "修改成功");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色")
    @OperLog(module = "角色管理", operation = "删除角色")
    @RequiresPermissions("sys:role:delete")
    public Result<Void> delete(
            @PathVariable Long id,
            @RequestParam(name = "force", defaultValue = "false") boolean force) {

        roleService.deleteRole(id, force);

        return Result.ok(null, "删除成功");
    }

    @PostMapping("/change/status")
    @Operation(summary = "变更角色状态")
    @OperLog(module = "角色管理", operation = "变更角色状态")
    @RequiresPermissions("sys:role:status")
    public Result<Void> changeStatus(@Valid @RequestBody SysRoleStatusDTO dto) {
        roleService.changeRoleStatus(dto);

        return Result.ok(null, "变更成功");
    }
}
