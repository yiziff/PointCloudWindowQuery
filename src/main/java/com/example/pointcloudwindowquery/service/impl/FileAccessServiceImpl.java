package com.example.pointcloudwindowquery.service.impl;


import com.example.pointcloudwindowquery.service.FileAccessService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Paths;

@Slf4j
@Service
public class FileAccessServiceImpl implements FileAccessService {

//读取文件 整个文件
    @Override
    public byte[] readFile(String filePath) throws IOException {
       log.info("读取文件： {}", filePath);
       return Files.readAllBytes(Paths.get(filePath));
    }
    //读取文件 指定范围

    @Override
    public byte[] readFileRange(String filePath, long start, long end) throws IOException {

        log.debug("读取文件范围: {} [{}-{}]", filePath, start, end);
        if (start > end) {
            throw new IllegalArgumentException("起始位置不能大于结束位置");
        }
        long length = end - start + 1;
        try (RandomAccessFile file =new RandomAccessFile(filePath,"r")){
            long fileSize = file.length();
            if(start >=fileSize)
            {
                log.warn("起始位置 {} 超出文件大小 {}", start, fileSize);
                return new byte[0];
            }
            if (end >= fileSize) {
                end = fileSize - 1;
                length = end - start + 1;
                log.debug("调整结束位置到文件末尾: {}", end);
            }
            byte[] data = new byte[(int) length];
            file.seek(start);
            file.readFully(data);

            return data;
        }


    }
    //检查文件是否存在
    @Override
    public boolean fileExists(String filePath) {
        log.debug("检查文件是否存在: {}", filePath);
        return Files.exists(Paths.get(filePath));//Paths.get(filePath)：把字符串路
        // 径转换成 Path 实例（相当于 “路径的结构化表示”，包含了路径的层级、文件名等信息）

    }
}

