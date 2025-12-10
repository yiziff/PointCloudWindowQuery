package com.example.pointcloudwindowquery.model;

import lombok.Data;

import java.util.Map;



    @Data
public class PointCloudWindowData {
    private int totalPoints;           // 窗口内总点数
    private BoundingBox actualBounds;  // 实际点云边界
    private byte[] pointData;          // 二进制点数据
    private Map<String, Object> metadata; // 元数据信息

    public PointCloudWindowData() {
        this.totalPoints = 0;
        this.pointData = new byte[0];
    }

}
