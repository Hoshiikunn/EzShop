package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import org.jasypt.encryption.StringEncryptor;
import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;

/**
 * 单元测试用 StringEncryptor 构造工具
 *
 * @author Hoshiikunn
 * @date 2026-12-08
 */
final class TestStringEncryptors {

    /**
     * 测试口令
     */
    private static final String PASSWORD = "dev-password";

    private TestStringEncryptors() {
    }

    /**
     * 构建与 starter 默认配置一致的加密器
     */
    static StringEncryptor stringEncryptor() {
        PooledPBEStringEncryptor encryptor = new PooledPBEStringEncryptor();
        SimpleStringPBEConfig config = new SimpleStringPBEConfig();
        config.setPassword(PASSWORD);
        config.setAlgorithm("PBEWITHHMACSHA512ANDAES_256");
        config.setKeyObtentionIterations("1000");
        config.setPoolSize("1");
        config.setProviderName("SunJCE");
        config.setSaltGeneratorClassName("org.jasypt.salt.RandomSaltGenerator");
        config.setIvGeneratorClassName("org.jasypt.iv.RandomIvGenerator");
        config.setStringOutputType("base64");
        encryptor.setConfig(config);
        return encryptor;
    }
}
