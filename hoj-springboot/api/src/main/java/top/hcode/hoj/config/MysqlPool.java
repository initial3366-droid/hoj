package top.hcode.hoj.config;

import com.alibaba.druid.pool.DruidDataSource;
import org.springframework.core.env.Environment;

/** Shared pool policy. The two services keep their own host selection and Nacos refresh scopes. */
public final class MysqlPool {
    private MysqlPool() {}

    public static DruidDataSource create(Environment config, String mysqlHost, int mysqlPort, String mysqlName,
                                         String username, String password, int defaultCapacity) {
        DruidDataSource pool = new DruidDataSource();
        String url = "jdbc:mysql://" + mysqlHost + ":" + mysqlPort + "/" + mysqlName + "?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowMultiQueries=true&rewriteBatchedStatements=true";
        pool.setUrl(url);
        pool.setUsername(username);
        pool.setPassword(password);
        pool.setDbType("mysql");
        pool.setDriverClassName(config.getRequiredProperty("spring.datasource.driver-class-name"));
        pool.setValidationQuery(config.getRequiredProperty("spring.datasource.validationQuery"));
        pool.setMaxActive(config.getProperty("spring.datasource.maxActive", Integer.class, defaultCapacity));
        pool.setInitialSize(config.getProperty("spring.datasource.initial-size", Integer.class, 10));
        pool.setPoolPreparedStatements(config.getProperty("spring.datasource.poolPreparedStatements", Boolean.class, true));
        pool.setMaxPoolPreparedStatementPerConnectionSize(config.getProperty("spring.datasource.maxPoolPreparedStatementPerConnectionSize", Integer.class, 20));
        pool.setTimeBetweenEvictionRunsMillis(config.getProperty("spring.datasource.timeBetweenEvictionRunsMillis", Integer.class, 60000));
        pool.setMinEvictableIdleTimeMillis(config.getProperty("spring.datasource.minEvictableIdleTimeMillis", Integer.class, 300000));
        pool.setTestWhileIdle(config.getProperty("spring.datasource.testWhileIdle", Boolean.class, true));
        pool.setTestOnBorrow(config.getProperty("spring.datasource.testOnBorrow", Boolean.class, false));
        pool.setTestOnReturn(config.getProperty("spring.datasource.testOnReturn", Boolean.class, false));
        pool.setConnectionErrorRetryAttempts(config.getProperty("spring.datasource.connectionErrorRetryAttempts", Integer.class, 3));
        pool.setBreakAfterAcquireFailure(config.getProperty("spring.datasource.breakAfterAcquireFailure", Boolean.class, true));
        pool.setTimeBetweenConnectErrorMillis(config.getProperty("spring.datasource.timeBetweenConnectErrorMillis", Integer.class, 300000));
        pool.setMinIdle(config.getProperty("spring.datasource.min-idle", Integer.class, 20));
        pool.setMaxWait(config.getProperty("spring.datasource.maxWait", Integer.class, 60000));
        return pool;
    }
}
