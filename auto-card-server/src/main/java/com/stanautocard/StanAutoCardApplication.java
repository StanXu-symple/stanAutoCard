package com.stanautocard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * StanAutoCard 主服务启动入口类。
 * 自动扫描 com.stanautocard 下挂载的所有代充 Agent 模块与 Web 服务组件。
 */
@SpringBootApplication(scanBasePackages = "com.stanautocard")
public class StanAutoCardApplication {

    /**
     * SQLite 默认相对路径环境变量名。
     */
    private static final String ENV_STAN_DB_PATH = "STAN_DB_PATH";

    /**
     * SQLite 默认落盘文件路径。
     */
    private static final String DEFAULT_DB_PATH = "./data/sqlite/stan_autocard.db";

    /**
     * 应用主启动方法：在初始化数据源前确保 SQLite 父级持久化目录已就绪。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        ensureSqliteDirectoryReady();
        SpringApplication.run(StanAutoCardApplication.class, args);
    }

    /**
     * 预先创建 SQLite 文件所在父目录，防止首次容器冷启动时 JDBC 无法建库。
     */
    private static void ensureSqliteDirectoryReady() {
        try {
            String rawDbPath = System.getenv(ENV_STAN_DB_PATH);
            if (rawDbPath == null || rawDbPath.isBlank()) {
                rawDbPath = DEFAULT_DB_PATH;
            }
            Path dbFile = Paths.get(rawDbPath).toAbsolutePath();
            Path parent = dbFile.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
        } catch (Exception ignored) {
            // 若使用内存库 URI 则忽略目录创建
        }
    }
}
