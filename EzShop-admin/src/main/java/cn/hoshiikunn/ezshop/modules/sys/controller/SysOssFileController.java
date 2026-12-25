package cn.hoshiikunn.ezshop.modules.sys.controller;

import cn.hoshiikunn.ezshop.common.annotation.OperLog;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssFilePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFileCleanVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFilePageVO;
import cn.hoshiikunn.ezshop.result.Result;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springdoc.api.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/**
 * OSS文件记录控制层
 *
 * @author Hoshiikunn 2026-12-13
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

    @PostMapping("/batch/delete")
    @Operation(summary = "批量删除文件记录")
    @OperLog(module = "OSS文件记录", operation = "删除文件记录")
    @RequiresPermissions("sys:oss:file:delete")
    public Result<Void> batchDelete(@RequestBody Set<Long> fileIds) {
        ossFileService.batchDeleteFiles(fileIds);

        return Result.ok(null, "删除成功");
    }

    @PostMapping("/clean")
    @Operation(summary = "手动对账清理")
    @OperLog(module = "OSS文件记录", operation = "手动对账清理")
    @RequiresPermissions("sys:oss:file:clean")
    public Result<SysOssFileCleanVO> clean() {
        SysOssFileCleanVO vo = ossFileService.cleanManually();

        return Result.ok(vo, "清理完成");
    }

    @GetMapping("/{id}/preview-url")
    @Operation(summary = "文件记录预览签名")
    @RequiresPermissions("sys:oss:file:preview")
    public Result<String> previewUrl(@PathVariable Long id) {
        String url = ossFileService.signPreviewUrl(id);

        return Result.ok(url);
    }
}