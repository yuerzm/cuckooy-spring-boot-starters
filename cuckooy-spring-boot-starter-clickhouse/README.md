# Cuckooy Spring Boot Starters

Java 21、Spring Boot 4.2.0、ClickHouse client-v2 0.11.3。根项目是 Maven 聚合与依赖管理 POM，首个子模块为 ClickHouse Starter。许可证为 [Apache-2.0](../LICENSE)。

在根目录执行 `mvn clean verify` 运行测试并打包。执行 `mvn clean install` 可供其他本地项目引用。普通构建无需签名或 Central 凭据。

## 使用 ClickHouse Starter

```xml
<dependency>
    <groupId>com.cuckooy.ocpp</groupId>
    <artifactId>cuckooy-spring-boot-starter-clickhouse</artifactId>
    <version>1.0.0</version>
</dependency>
```

使用 `cuckoo.clickhouse` 前缀。默认关闭，启用时需要提供地址、用户名和非空密码。已有 `com.clickhouse.client.api.Client` Bean 时跳过自动配置。

```yaml
cuckoo:
  clickhouse:
    enabled: true
    endpoint: http://localhost:8123
    username: ${CLICKHOUSE_USERNAME}
    password: ${CLICKHOUSE_PASSWORD}
    database: default
    max-connections: 16
    connection-request-timeout: 5s
    keep-alive-timeout: 60s
    server-settings:
      "[max_threads]": "4"
```

## 发布至 Maven Central

1. 在 [Central Portal](https://central.sonatype.com/) 验证覆盖 `com.cuckooy.ocpp` 的命名空间，确认仓库公开可访问、版本未发布且父子版本一致。
2. 生成 Central 用户令牌，将令牌用户名和密码分别注入 `CENTRAL_USERNAME` 和 `CENTRAL_PASSWORD`。项目提供的 `../settings.example.xml` 只引用环境变量。也可以把其中的 server 合并到个人 Maven 设置，此时省略下方的 `-s settings.example.xml`。
3. 将签名公钥发布到 Central 支持的公钥服务器。通过本地秘密管理器或 CI 注入 ASCII Armor 格式的私钥 `MAVEN_GPG_KEY` 和口令 `MAVEN_GPG_PASSPHRASE`。使用 Maven GPG 插件的 BC 签名器，无需本地 GPG 可执行程序。切勿提交私钥或令牌。
4. 在根目录执行签名验证，该命令不会上传文件。

```sh
mvn -s settings.example.xml -Pcentral clean verify
```

5. 确认发布内容后，在根目录执行以下命令上传父 POM、子模块、源码、Javadoc 和签名。

```sh
mvn -s settings.example.xml -Pcentral clean deploy
```

插件等待 Central 校验完成。配置为 `autoPublish=false`，请在 Portal 的 Deployments 页面检查后手动发布。正式发布的版本不可覆盖。详见 [Sonatype Maven 发布指南](https://central.sonatype.org/publish/publish-portal-maven/)。
