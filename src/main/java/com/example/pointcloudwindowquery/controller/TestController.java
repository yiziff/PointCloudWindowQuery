package com.example.pointcloudwindowquery.controller;

import com.example.pointcloudwindowquery.service.impl.FileAccessServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@Slf4j
@RestController
@RequestMapping("/test")
public class TestController {


    @Autowired
    private FileAccessServiceImpl fileAccessService;
    @GetMapping("/test")
            public String testFileAccess(@RequestParam String filepath)
            {
                boolean exists= fileAccessService.fileExists(filepath);
                if(!exists){
                    return "File not exists";
                }
                byte[] data= null;
                try {
                    data = fileAccessService.readFileRange(filepath,0,99);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                try {
                    log.info("文件存在，大小: {} 字节，前100字节读取成功，实际读取: {} 字节",
                            Files.size(Paths.get(filepath)), data.length);
                    return String.format("文件存在，大小: %d 字节，前100字节读取成功，实际读取: %d 字节",
                            Files.size(Paths.get(filepath)), data.length);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }}

//
//public class TestController {
//    @Autowired
//    private FileAccessServiceImpl fileAccessService;
//    @GetMapping("/test")
//    public String testFileAccess(@RequestParam String filepath){
//        boolean exists= fileAccessService.fileExists(filepath);
//        if(!exists){
//            return "File not exists";
//        }
//        byte[] data= null;
//        try {
//            data = fileAccessService.readFileRange(filepath,0,99);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//        try {
//
//            log.info("文件存在，大小: {} 字节，前100字节读取成功，实际读取: {} 字节",
//                    java.nio.file.Files.size(java.nio.file.Paths.get(filepath)), data.length);
//            return String.format("文件存在，大小: %d 字节，前100字节读取成功，实际读取: %d 字节",
//                    java.nio.file.Files.size(java.nio.file.Paths.get(filepath)), data.length);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//    }
//}
