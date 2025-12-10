// src/main/java/com/example/pointcloud/controller/ParserTestController.java
package com.example.pointcloudwindowquery.controller;

import com.example.pointcloudwindowquery.model.BoundingBox;
import com.example.pointcloudwindowquery.model.PointCloudMetadata;
import com.example.pointcloudwindowquery.model.PointCloudWindowData;
import com.example.pointcloudwindowquery.service.impl.PointCloudParserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@RestController
@RequestMapping("/api/pointcloud")
public class ParserTestController {
    
    @Autowired
    private PointCloudParserService parserService;
    
    @PostMapping("/test-metadata")
    public String testMetadata(@RequestBody PointCloudMetadata metadata) {
        try {
            // 测试属性解析和点大小计算
            int pointSize = parserService.calculatePointSize(metadata.getAttributes());
            
            return String.format("元数据测试成功！\n" +
                    "点云名称: %s\n" +
                    "总点数: %d\n" +
                    "每个点大小: %d 字节\n" +
                    "属性数量: %d\n" +
                    "编码方式: %s",
                    metadata.getName(),
                    metadata.getPoints(),
                    pointSize,
                    metadata.getAttributes().size(),
                    metadata.getEncoding());
                    
        } catch (Exception e) {
            return "元数据测试失败: " + e.getMessage();
        }
    }

    @GetMapping("/window")
    public String getWindowData(@RequestParam String dataPath,
                                @RequestParam double minX, @RequestParam double minY, @RequestParam double minZ,
                                @RequestParam double maxX, @RequestParam double maxY, @RequestParam double maxZ,
                                @RequestParam(required = false) String outputPath) {
        try {
            BoundingBox window = new BoundingBox();
            window.setMin(new double[]{minX, minY, minZ});
            window.setMax(new double[]{maxX, maxY, maxZ});

            log.info("=== 开始调试点云查询 ===");
            log.info("数据路径: {}", dataPath);
            log.info("查询窗口: min[{}, {}, {}] max[{}, {}, {}]", minX, minY, minZ, maxX, maxY, maxZ);

            PointCloudWindowData result = parserService.parseWindowData(dataPath, window);

            if (outputPath != null && !outputPath.isBlank()) {
                Path targetPath = Paths.get(outputPath);
                if (targetPath.getParent() != null) {
                    Files.createDirectories(targetPath.getParent());
                }
                Files.write(targetPath, result.getPointData());
                log.info("窗口数据已写入文件: {} ({} 字节)", targetPath, result.getPointData().length);
                return String.format("窗口数据保存成功！\n输出路径: %s\n总点数: %d\n数据大小: %d 字节",
                        targetPath, result.getTotalPoints(), result.getPointData().length);
            }

            log.info("=== 查询结果 ===");
            log.info("总点数: {}", result.getTotalPoints());
            log.info("数据大小: {} 字节", result.getPointData().length);
            log.info("实际边界: {}", result.getActualBounds());

            return String.format("窗口数据获取成功！\n" +
                            "总点数: %d\n" +
                            "数据大小: %d 字节",
                    result.getTotalPoints(), result.getPointData().length);

        } catch (Exception e) {
            log.error("获取窗口数据失败", e);
            return "获取窗口数据失败: " + e.getMessage();
        }
    }
}