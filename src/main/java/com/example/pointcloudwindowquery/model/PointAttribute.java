package com.example.pointcloudwindowquery.model;

import lombok.Data;
import java.util.List;

@Data
public class PointAttribute {
    private String name;          // 属性名称
    private String description;  // 描述
    private int size;            // 总大小（字节）
    private int numElements;     // 元素数量
    private int elementSize;     // 每个元素大小
    private String type;          // 数据类型
    private double[] min;        // 最小值
    private double[] max;        // 最大值
    private double[] scale;      // 缩放因子
    private double[] offset;     // 偏移量
    private List<Integer> histogram; // 直方图（可选）
}