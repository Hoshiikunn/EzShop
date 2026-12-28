package cn.hoshiikunn.ezshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/**
 * 前台会员端 启动类
 *
 * @author Hoshiikunn 2026-12-28
 */
@SpringBootApplication
@ConfigurationPropertiesScan
// 暂排除 common oss 包：其 OssUploadServiceImpl 依赖 admin 侧 OssConfigProvider 实现
// TODO C 单元头像上传时改为 OssConfigProvider 实现下沉 common 共享，再移除此排除
@ComponentScan(basePackages = "cn.hoshiikunn.ezshop",
        excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = "cn\\.hoshiikunn\\.ezshop\\.oss\\..*"))
public class AppApplication {

    public static void main(String[] args) {
        SpringApplication.run(AppApplication.class, args);
    }

}
