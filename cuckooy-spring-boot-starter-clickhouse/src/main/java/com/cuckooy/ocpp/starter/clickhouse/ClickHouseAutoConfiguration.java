package com.cuckooy.ocpp.starter.clickhouse;

import com.clickhouse.client.api.Client;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.time.temporal.ChronoUnit;
import java.util.UUID;

@AutoConfiguration
@ConditionalOnClass(Client.class)
@ConditionalOnMissingBean(Client.class)
@ConditionalOnProperty(name = ClickHouseProperties.ENABLED, havingValue = "true")
@EnableConfigurationProperties(ClickHouseProperties.class)
public class ClickHouseAutoConfiguration {

    private final ClickHouseProperties properties;

    public ClickHouseAutoConfiguration(ClickHouseProperties properties) {
        this.properties = properties;
    }

    @Bean
    public Client client() {
        Client.Builder builder = new Client.Builder()
            .addEndpoint(properties.getEndpoint())
            .setOptions(properties.getOptions())
            .setUsername(properties.getUsername())
            .setPassword(properties.getPassword());

        if (properties.getDatabase() != null) {
            builder.setDefaultDatabase(properties.getDatabase());
        }
        if (properties.getClientName() != null) {
            builder.setClientName(properties.getClientName() + "@" + UUID.randomUUID());
        }
        if (properties.getConnectTimeout() != null) {
            builder.setConnectTimeout(properties
                .getConnectTimeout()
                .toMillis());
        }
        if (properties.getSocketTimeout() != null) {
            builder.setSocketTimeout(properties
                .getSocketTimeout()
                .toMillis());
        }
        if (properties.getExecutionTimeout() != null) {
            builder.setExecutionTimeout(properties
                .getExecutionTimeout()
                .toMillis(), ChronoUnit.MILLIS);
        }
        if (properties.getMaxRetries() != null) {
            builder.setMaxRetries(properties.getMaxRetries());
        }
        if (properties.getConnectionPoolEnabled() != null) {
            builder.enableConnectionPool(properties.getConnectionPoolEnabled());
        }
        if (properties.getMaxConnections() != null) {
            builder.setMaxConnections(properties.getMaxConnections());
        }
        if (properties.getConnectionTtl() != null) {
            builder.setConnectionTTL(properties
                .getConnectionTtl()
                .toMillis(), ChronoUnit.MILLIS);
        }
        if (properties.getConnectionRequestTimeout() != null) {
            builder.setConnectionRequestTimeout(properties
                .getConnectionRequestTimeout()
                .toMillis(), ChronoUnit.MILLIS);
        }
        if (properties.getKeepAliveTimeout() != null) {
            builder.setKeepAliveTimeout(properties
                .getKeepAliveTimeout()
                .toMillis(), ChronoUnit.MILLIS);
        }
        if (properties.getConnectionReuseStrategy() != null) {
            builder.setConnectionReuseStrategy(properties.getConnectionReuseStrategy());
        }
        properties
            .getServerSettings()
            .forEach(builder::serverSetting);
        return builder.build();
    }
}
