package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "milktea.upload")
public class UploadProperties {

    /** 上传文件存储目录（绝对路径或相对于工作目录；默认 ../data/uploads 对应仓库根目录） */
    private String dir = "../data/uploads";

    public String getDir() {
        return dir;
    }

    public void setDir(String dir) {
        this.dir = dir;
    }
}
