package com.example.pointcloudwindowquery.model;

import lombok.Data;
import java.util.List;

@Data
public class PointCloudMetadata {
    private String version;          // 版本号 "2.0"
    private String name;             // 点云名称
    private String description;      // 描述
    private long points;             // 总点数
    private String projection;       // 投影信息
    private HierarchyInfo hierarchy; // 层级信息
    private double[] offset;         // 偏移量
    private double[] scale;          // 缩放因子
    private double spacing;          // 点间距
    private BoundingBox boundingBox; // 包围盒（对象形式）
    private String encoding;         // 编码方式 "DEFAULT"
    private List<PointAttribute> attributes; // 属性列表

    @Data
    public static class HierarchyInfo {
        private long firstChunkSize; // 第一个层级块大小
        private int stepSize;        // 步长
        private int depth;           // 深度
    }

    @Data
    public static class BoundingBox {
        private double[] min; // 最小值
        private double[] max; // 最大值
    }
}