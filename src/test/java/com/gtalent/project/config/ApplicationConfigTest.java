package com.gtalent.project.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/** 防止「每次重啟清空資料」與「部署時誤用 local profile」的設定回歸。 */
class ApplicationConfigTest {

    @Test
    void sqlInitIsDisabledBecauseSchemaSqlDropsTables() throws Exception {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yaml"));
        Properties props = yaml.getObject();

        assertThat(props).isNotNull();
        assertThat(props.getProperty("spring.sql.init.mode")).isEqualTo("never");

        String schema = new String(new ClassPathResource("schema.sql").getInputStream().readAllBytes());
        assertThat(schema).as("schema.sql 含 DROP TABLE，因此 sql.init 必須保持關閉").contains("DROP TABLE");
    }

    @Test
    void dockerComposeDoesNotRunAppWithLocalProfile() throws Exception {
        String compose = Files.readString(Path.of("docker-compose.yml"));

        assertThat(compose).doesNotContainPattern("SPRING_PROFILES_ACTIVE:\\s*local");
        assertThat(compose).contains("APP_SECURITY_ADMIN_PASSWORD");
        assertThat(compose).doesNotContain("./Src/");
        assertThat(compose).doesNotContainPattern("-\\s*\"(3307|6379|9200):");
    }
}
