package com.enterprisehub.export.service;

import com.enterprisehub.config.MinioProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class ExportObjectStorageService {

    private final MinioClient minioClient;
    private final MinioClient downloadClient;
    private final MinioProperties properties;

    public ExportObjectStorageService(MinioClient minioClient, MinioProperties properties) {
        this.minioClient = minioClient;
        this.properties = properties;
        this.downloadClient = MinioClient.builder()
                .endpoint(properties.publicEndpoint())
                .credentials(properties.accessKey(), properties.secretKey())
                .region("us-east-1")
                .build();
    }

    public void putCsv(String objectKey, String content) {
        try (ByteArrayInputStream input = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8))) {
            ensureBucket();
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(properties.bucket())
                    .object(objectKey)
                    .stream(input, input.available(), -1)
                    .contentType("text/csv; charset=utf-8")
                    .build());
        } catch (Exception exception) {
            throw new IllegalStateException("export object upload failed", exception);
        }
    }

    public String downloadUrl(String objectKey) {
        try {
            return downloadClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(properties.bucket())
                    .object(objectKey)
                    .expiry(10, TimeUnit.MINUTES)
                    .build());
        } catch (Exception exception) {
            throw new IllegalStateException("export download URL cannot be generated", exception);
        }
    }

    private void ensureBucket() throws Exception {
        if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(properties.bucket()).build())) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(properties.bucket()).build());
        }
    }
}
