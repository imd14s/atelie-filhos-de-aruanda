package com.atelie.ecommerce.infrastructure.storage;

import org.testcontainers.DockerClientFactory;

public class TestContainersDebug {
    public static void main(String[] args) {
        try {
            System.out.println("DOCKER_API_VERSION: " + System.getenv("DOCKER_API_VERSION"));
            boolean available = DockerClientFactory.instance().isDockerAvailable();
            System.out.println("Docker available: " + available);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
