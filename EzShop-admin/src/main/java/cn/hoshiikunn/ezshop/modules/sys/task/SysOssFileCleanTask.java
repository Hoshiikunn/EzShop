package cn.hoshiikunn.ezshop.modules.sys.task;

import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * OSS 待清理文件清理任务
 * <p>
 * 定时清理状态为待清理的文件
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SysOssFileCleanTask {

    private final SysOssFileService ossFileService;

    /**
     * 定时清理
     * <p>
     * 上一次执行结束后 间隔 oss.clean-interval 再执行下一次
     */
    @Scheduled(fixedDelayString = "${oss.clean-interval:PT1H}")
    public void clean() {
        try {
            int cleaned = ossFileService.cleanPendingFiles();
            log.info("OSS 待清理文件清理完成 本次清理 {} 个", cleaned);
        } catch (Exception e) {
            log.error("OSS 待清理文件清理异常", e);
        }
    }
}
