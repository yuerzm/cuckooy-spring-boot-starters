package com.cuckooy.ocpp.starter.clickhouse;

import com.clickhouse.client.api.Client;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ClickHouseAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ClickHouseAutoConfiguration.class));

    private final ApplicationContextRunner enabled = runner.withPropertyValues(
        "cuckoo.clickhouse.enabled=true",
        "cuckoo.clickhouse.endpoint=http://localhost:8123",
        "cuckoo.clickhouse.username=test",
        "cuckoo.clickhouse.password=test");

    @Test
    void disabledByDefault() {
        runner.run(context -> assertThat(context).doesNotHaveBean(Client.class)
            .doesNotHaveBean(ClickHouseProperties.class));
    }

    @Test
    void skipsMissingClientLibrary() {
        runner.withClassLoader(new FilteredClassLoader(Client.class))
            .withPropertyValues("cuckoo.clickhouse.enabled=true")
            .run(context -> assertThat(context).doesNotHaveBean(ClickHouseProperties.class));
    }

    @Test
    void backsOffForExistingClientWithoutRequiringProperties() {
        runner.withPropertyValues("cuckoo.clickhouse.enabled=true")
            .withBean("customClient", Client.class, () -> new Client.Builder()
                .addEndpoint("http://localhost:8123").setUsername("test").setPassword("test").build())
            .run(context -> assertThat(context).hasSingleBean(Client.class).hasBean("customClient")
                .doesNotHaveBean(ClickHouseProperties.class));
    }

    @Test
    void validatesRequiredPropertiesWhenEnabled() {
        runner.withPropertyValues("cuckoo.clickhouse.enabled=true")
            .run(context -> assertThat(context.getStartupFailure())
                .hasRootCauseMessage("ClickHouse server endpoint must not be blank"));
    }

    @Test
    void rejectsMalformedEndpoint() {
        enabled.withPropertyValues("cuckoo.clickhouse.endpoint=localhost:8123")
            .run(context -> assertThat(context).hasFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "database=", "client-name=", "max-connections=0", "max-retries=-1",
        "connect-timeout=-1ms", "socket-timeout=-1s", "execution-timeout=-1s",
        "connection-request-timeout=1ns", "connection-ttl=-2ms", "keep-alive-timeout=-1s"
    })
    void rejectsInvalidOptions(String option) {
        enabled.withPropertyValues("cuckoo.clickhouse." + option).run(context ->
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(IllegalArgumentException.class)
                .hasStackTraceContaining("cuckoo.clickhouse." + option.split("=")[0]));
    }

    @Test
    void acceptsZeroTimeoutsAndDefaultConnectionLifetimes() {
        enabled.withPropertyValues("cuckoo.clickhouse.socket-timeout=0", "cuckoo.clickhouse.max-retries=0",
            "cuckoo.clickhouse.connection-ttl=-1ms", "cuckoo.clickhouse.keep-alive-timeout=-1ms")
            .run(context -> assertThat(context).hasSingleBean(Client.class));
    }

    @Test
    void usesClientDefaultsForOptionalSettings() {
        enabled.run(context -> {
            assertThat(context).hasSingleBean(Client.class);
            assertThat(context.getBean(Client.class).getDefaultDatabase()).isEqualTo("default");
        });
    }

    @Test
    void bindsPoolTimeoutsWithMinutesAndDefaultMilliseconds() {
        enabled.withPropertyValues(
            "cuckoo.clickhouse.connection-request-timeout=500",
            "cuckoo.clickhouse.keep-alive-timeout=1m"
        ).run(context -> assertThat(context.getBean(Client.class).getConfiguration())
            .containsEntry("connection_request_timeout", "500")
            .containsEntry("http_keep_alive_timeout", "60000"));
    }

    @Test
    void bindsClientOptionsAndServerSettings() {
        enabled.withPropertyValues(
            "cuckoo.clickhouse.database=telemetry",
            "cuckoo.clickhouse.client-name=consumer",
            "cuckoo.clickhouse.connect-timeout=2s",
            "cuckoo.clickhouse.socket-timeout=15s",
            "cuckoo.clickhouse.execution-timeout=1m",
            "cuckoo.clickhouse.connection-ttl=5m",
            "cuckoo.clickhouse.max-retries=2",
            "cuckoo.clickhouse.options[max_open_connections]=8",
            "cuckoo.clickhouse.options[socket_keepalive]=true",
            "cuckoo.clickhouse.max-connections=16",
            "cuckoo.clickhouse.connection-request-timeout=500ms",
            "cuckoo.clickhouse.keep-alive-timeout=3s",
            "cuckoo.clickhouse.server-settings[max_threads]=4"
        ).run(context -> assertThat(context.getBean(Client.class).getConfiguration())
            .containsEntry("database", "telemetry")
            .hasEntrySatisfying("client_name", name -> assertThat(name).startsWith("consumer@"))
            .containsEntry("connection_timeout", "2000")
            .containsEntry("socket_timeout", "15000")
            .containsEntry("max_execution_time", "60000")
            .containsEntry("connection_ttl", "300000")
            .containsEntry("retry", "2")
            .containsEntry("socket_keepalive", "true")
            .containsEntry("max_open_connections", "16")
            .containsEntry("connection_request_timeout", "500")
            .containsEntry("http_keep_alive_timeout", "3000")
            .containsEntry("clickhouse_setting_max_threads", "4"));
    }
}
