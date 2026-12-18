package com.cuckooy.ocpp.starter.clickhouse;

import com.clickhouse.client.api.ConnectionReuseStrategy;
import com.clickhouse.client.api.transport.HttpEndpoint;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.Assert;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Setter
@ConfigurationProperties(prefix = ClickHouseProperties.PREFIX)
public class ClickHouseProperties implements InitializingBean {

    public static final String PREFIX = "cuckoo.clickhouse";
    public static final String ENABLED = PREFIX + ".enabled";

    private boolean enabled;
    private String endpoint;
    private String username;
    private String password;
    private String database;
    private Duration connectTimeout;
    private Duration socketTimeout;
    private Duration executionTimeout;
    private Integer maxRetries;
    private Boolean connectionPoolEnabled;
    private Integer maxConnections;
    private Duration connectionTtl;

    /**
     * Maximum wait for a connection from the pool.
     */
    private Duration connectionRequestTimeout;

    /**
     * How long an idle connection stays available for reuse.
     */
    private Duration keepAliveTimeout;

    private ConnectionReuseStrategy connectionReuseStrategy;
    private String clientName;

    /**
     * Native client-v2 options. Explicit starter properties take precedence.
     */
    private Map<String, String> options = new LinkedHashMap<>();
    /**
     * ClickHouse settings applied to each request.
     */
    private Map<String, String> serverSettings = new LinkedHashMap<>();

    @Override
    public void afterPropertiesSet() {
        if (!enabled) {
            return;
        }

        Assert.hasText(endpoint, "ClickHouse server endpoint must not be blank");
        Assert.hasText(username, "ClickHouse server username must not be blank");
        Assert.hasText(password, "ClickHouse server password must not be blank");

        // Use the same URL validation as Client.Builder.addEndpoint.
        new HttpEndpoint(endpoint);
        if (database != null) {
            Assert.hasText(database, PREFIX + ".database must not be blank");
        }
        if (clientName != null) {
            Assert.hasText(clientName, PREFIX + ".client-name must not be blank");
        }

        Assert.isTrue(maxConnections == null || maxConnections > 0, PREFIX + ".max-connections must be positive");
        Assert.isTrue(maxRetries == null || maxRetries >= 0, PREFIX + ".max-retries must not be negative");

        validateTimeout("connect-timeout", connectTimeout);
        validateTimeout("socket-timeout", socketTimeout);
        validateTimeout("execution-timeout", executionTimeout);
        validateTimeout("connection-request-timeout", connectionRequestTimeout);
        
        // The client uses -1 ms for its default connection lifetime and keep-alive policy.
        validateLifetime("connection-ttl", connectionTtl);
        validateLifetime("keep-alive-timeout", keepAliveTimeout);
    }

    private static void validateLifetime(String name, Duration value) {
        if (!Duration
            .ofMillis(-1)
            .equals(value)) {
            validateTimeout(name, value);
        }
    }

    private static void validateTimeout(String name, Duration value) {
        if (value == null) {
            return;
        }
        Assert.isTrue(!value.isNegative(), PREFIX + "." + name + " must not be negative");
        Assert.isTrue(value.getNano() % 1_000_000 == 0, PREFIX + "." + name + " must use whole milliseconds");
    }
}
