package org.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@SpringBootApplication
public class TicketApplication {

    public static void main(String[] args) {
        loadDotEnv();
        SpringApplication.run(TicketApplication.class, args);
    }

    /**
     * 从项目根目录 .env 加载敏感配置到系统属性，供 application.yml 占位符使用。
     */
    private static void loadDotEnv() {
        Path envFile = resolveEnvFile();
        if (envFile == null || !Files.exists(envFile)) {
            System.out.println("[warn] .env not found. Please copy .env.example to .env");
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(envFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int idx = line.indexOf('=');
                if (idx <= 0) {
                    continue;
                }
                String key = line.substring(0, idx).trim();
                String value = line.substring(idx + 1).trim();
                if (System.getenv(key) == null && System.getProperty(key) == null) {
                    System.setProperty(key, value);
                }
            }
            System.out.println("[info] loaded secrets from " + envFile.toAbsolutePath());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read .env: " + envFile, e);
        }
    }

    private static Path resolveEnvFile() {
        Path[] candidates = new Path[]{
                Paths.get(".env"),
                Paths.get("..", ".env"),
                Paths.get(System.getProperty("user.dir"), ".env")
        };
        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate.toAbsolutePath().normalize();
            }
        }
        return null;
    }
}
