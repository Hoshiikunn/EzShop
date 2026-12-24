package cn.hoshiikunn.ezshop.modules.sys.task;

import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * OSS 待清理文件清理任务
 * <p>
 * 由 xxl-job 调度
 *
 * @author Hoshiikunn
 * @date 2026-12-15
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SysOssFileCleanTask {

    private final SysOssFileService ossFileService;

    /**
     * 清理 "待清理" 文件，失败上报调度中心
     */
    @XxlJob("ossFileCleanHandler")
    public void clean() {
        try {
            int cleaned = ossFileService.cleanPendingFiles();
            XxlJobHelper.log("OSS 待清理文件清理完成 本次清理 {} 个", cleaned);
            XxlJobHelper.handleSuccess("本次清理 " + cleaned + " 个");
        } catch (Exception e) {
            log.error("OSS 待清理文件清理异常", e);
            XxlJobHelper.log(e);
            XxlJobHelper.handleFail("清理异常：" + e.getMessage());
        }
    }
}
