package top.hcode.hoj.config;

import com.alibaba.druid.pool.DruidDataSource;
import org.springframework.core.env.Environment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

/**
 * @Author: Himit_ZH
 * @Date: 2021/5/21 17:57
 * @Description:
 */
@Configuration
@Slf4j(topic = "hoj")
@RefreshScope
public class DruidConfigure {

    @Value("${mysql-username}")
    private String username;

    @Value("${mysql-password}")
    private String password;

    @Value("${mysql-host}")
    private String host;

    @Value("${mysql-port}")
    private Integer port;

    @Value("${mysql-name}")
    private String name;

    @Autowired
    private DataSourceConfigure dataSourceConfigure;

    @Bean(name = "datasource")
    @RefreshScope
    public DruidDataSource dataSource(Environment config) {

        String mysqlHost = Optional.ofNullable(dataSourceConfigure.getHost()).orElseGet(() -> host);
        Integer mysqlPort = Optional.ofNullable(dataSourceConfigure.getPort()).orElseGet(() -> port);
        String mysqlName = Optional.ofNullable(dataSourceConfigure.getName()).orElseGet(() -> name);
        String mysqlUsername = Optional.ofNullable(dataSourceConfigure.getUsername()).orElseGet(() -> username);
        String mysqlUserPassword = Optional.ofNullable(dataSourceConfigure.getPassword()).orElseGet(() -> password);

        log.info("MySQL pool configured for database {}", mysqlName);

        return MysqlPool.create(config, mysqlHost, mysqlPort, mysqlName, mysqlUsername, mysqlUserPassword, 200);
    }
}
