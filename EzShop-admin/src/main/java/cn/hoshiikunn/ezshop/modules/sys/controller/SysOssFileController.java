package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssFilePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssFilePageVO;
import cn.hoshiikunn.ezshop.result.Result;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springdoc.api.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * OSS文件记录控制层
 */
@Tag(name = "OSS文件记录")
@RestController
@RequestMapping("/admin/sys/oss/file")
@RequiredArgsConstructor
public class SysOssFileController {

    private final SysOssFileService ossFileService;

    @GetMapping("/page")
    @Operation(summary = "文件记录分页条件查询")
    @RequiresPermissions("sys:oss:file:page")
    public Result<Page<SysOssFilePageVO>> page(@Validated @ParameterObject SysOssFilePageDTO dto) {
        Page<SysOssFilePageVO> vo = ossFileService.pageOssFile(dto);

        return Result.ok(vo);
    }
}