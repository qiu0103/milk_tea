package com.milktea.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UploadPropertiesTest {

    @TempDir
    Path temp;

    @Test
    void findRepoRootDetectsBackendAndCustomerApp() throws Exception {
        Path root = temp.resolve("milk_tea");
        Files.createDirectories(root.resolve("backend"));
        Files.createDirectories(root.resolve("customer-app"));

        assertEquals(root, UploadProperties.findRepoRoot(root.resolve("backend")));
        assertEquals(root, UploadProperties.findRepoRoot(root));
    }

    @Test
    void resolveFromRepoRootPrefersDataUploadsWithFiles() throws Exception {
        Path root = temp.resolve("milk_tea");
        Path uploads = Files.createDirectories(root.resolve("data/uploads"));
        Files.writeString(uploads.resolve("a.jpg"), "x");
        Files.createDirectories(root.resolve("backend"));
        Files.createDirectories(root.resolve("customer-app"));
        // Wrong relative path that IDEA would hit with cwd=repo root and dir=../data/uploads
        Files.createDirectories(temp.resolve("data/uploads"));

        Path resolved = UploadProperties.resolveUploadDir(root, "../data/uploads");
        assertEquals(uploads.toAbsolutePath().normalize(), resolved);
    }

    @Test
    void resolveFromBackendCwdUsesRepoDataUploads() throws Exception {
        Path root = temp.resolve("milk_tea");
        Path uploads = Files.createDirectories(root.resolve("data/uploads"));
        Files.writeString(uploads.resolve("a.jpg"), "x");
        Path backend = Files.createDirectories(root.resolve("backend"));
        Files.createDirectories(root.resolve("customer-app"));
        Files.createDirectories(backend.resolve("data/uploads"));

        Path resolved = UploadProperties.resolveUploadDir(backend, "../data/uploads");
        assertEquals(uploads.toAbsolutePath().normalize(), resolved);
    }
}
