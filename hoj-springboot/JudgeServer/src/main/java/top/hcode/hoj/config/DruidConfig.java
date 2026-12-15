package top.hcode.hoj.config;

import com.alibaba.druid.pool.DruidDataSource;
import org.springframework.core.env.Environment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

/**
 * @Author: Himit_ZH
 * @Date: 2021/5/21 17:57
 * @Description:
 */
@Configuration
@Slf4j(topic = "hoj")
@RefreshScope
public class DruidConfig {

    @Value("${hoj.db.username:root}")
    private String username;

    @Value("${hoj.db.password:hoj123456}")
    private String password;

    @Value("${hoj.db.host:172.20.0.3}")
    private String host;

    @Value("${hoj.db.port:3306}")
    private Integer port;

    @Value("${hoj.db.public-host:172.20.0.3}")
    private String publicHost;

    @Value("${hoj.db.public-port:3306}")
    private Integer publicPort;

    @Value("${hoj.db.name:hoj}")
    private String name;

    @Bean(name = "datasource")
    @RefreshScope
    public DruidDataSource dataSource(Environment config) {

        String mysqlHost = publicHost;
        Integer mysqlPort = publicPort;
        if (Objects.equals(publicHost, host)) {
            // 如果judgeServer访问的mysql的host与backend访问的一致，则用backend的端口号
            mysqlPort = port;
        }
        String mysqlName = name;
        String mysqlUsername = username;
        String mysqlUserPassword = password;

        log.info("MySQL pool configured for database {}", mysqlName);

        return MysqlPool.create(config, mysqlHost, mysqlPort, mysqlName, mysqlUsername, mysqlUserPassword, 40);
    }
}
