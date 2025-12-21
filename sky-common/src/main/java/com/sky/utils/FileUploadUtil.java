package com.sky.utils;

import com.sky.constant.MessageConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Slf4j
public class FileUploadUtil {
    public String upload(MultipartFile multipartFile) throws IOException {
        log.info("文件上传:{}", multipartFile.getOriginalFilename());

        // 1. 生成文件名
        String originalFilename = multipartFile.getOriginalFilename();
        String objectName = UUID.randomUUID().toString() +
                originalFilename.substring(originalFilename.lastIndexOf("."));

        // 2. 关键修改：使用相对路径，而不是绝对路径
        // 获取项目根目录
        String projectRoot = System.getProperty("user.dir");
        log.info("项目根目录: {}", projectRoot);

        // 构建相对路径（相对于项目根目录）
        String relativePath = "/sky-common/src/main/resources/static/images/";
        String fullPath = projectRoot + relativePath + objectName;


        // 4. 保存文件
        File destFile = new File(fullPath);
        log.info("文件保存路径: {}", destFile.getAbsolutePath());

        multipartFile.transferTo(destFile);

        // 5. 验证文件是否真的保存了
        if (destFile.exists()) {
            log.info("文件保存成功，大小: {} bytes", destFile.length());
        } else {
            log.error(MessageConstant.UPLOAD_FAILED);
            throw new IOException(MessageConstant.UPLOAD_FAILED);
        }

        // 6. 返回URL
        return "http://localhost:9000/images/" + objectName;
    }
}