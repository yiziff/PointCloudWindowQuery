package com.example.pointcloudwindowquery.service;

import java.io.IOException;

public interface FileAccessService {
    /**
     * 读取整个文件
     */
    byte[] readFile(String filePath) throws IOException;

    /**
     * 读取文件的指定范围（模拟HTTP Range请求）
     * @param filePath 文件路径
     * @param start 起始位置（字节）
     * @param end 结束位置（字节）
     * @return 文件数据
     */
    byte[] readFileRange(String filePath, long start, long end) throws IOException;

    /**
     * 检查文件是否存在
     */
    boolean fileExists(String filePath);
}
