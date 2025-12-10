// src/main/java/com/example/pointcloudwindowquery/Utils/GeometryUtils.java
package com.example.pointcloudwindowquery.Utils;

import com.example.pointcloudwindowquery.model.BoundingBox;

/**
 * 几何计算工具类
 * 用于处理点云数据的空间几何计算
 */
public class GeometryUtils {
    
    private GeometryUtils() {
        // 工具类，防止实例化
    }
    
    /**
     * 创建子节点的包围盒（根据八叉树索引）
     * @param parentBox 父节点包围盒
     * @param index 子节点索引（0-7）
     * @return 子节点包围盒
     */
    public static BoundingBox createChildBoundingBox(BoundingBox parentBox, int index) {
        if (parentBox == null || parentBox.getMin() == null || parentBox.getMax() == null) {
            throw new IllegalArgumentException("父节点包围盒无效");
        }
        
        if (index < 0 || index > 7) {
            throw new IllegalArgumentException("子节点索引必须在0-7之间");
        }
        
        double[] min = parentBox.getMin().clone();
        double[] max = parentBox.getMax().clone();
        double[] size = {
            max[0] - min[0],
            max[1] - min[1], 
            max[2] - min[2]
        };
        
        // 根据索引计算子包围盒
        // 索引的二进制位表示：bit2=X轴, bit1=Y轴, bit0=Z轴
        // 0=左-下-前, 1=左-下-后, 2=左-上-前, 3=左-上-后
        // 4=右-下-前, 5=右-下-后, 6=右-上-前, 7=右-上-后
        
        // Z轴分割（最低位）
        if ((index & 0b0001) > 0) {
            // 后部：Z轴增加
            min[2] += size[2] / 2;
        } else {
            // 前部：Z轴减少
            max[2] -= size[2] / 2;
        }
        
        // Y轴分割（中间位）
        if ((index & 0b0010) > 0) {
            // 上部：Y轴增加
            min[1] += size[1] / 2;
        } else {
            // 下部：Y轴减少
            max[1] -= size[1] / 2;
        }
        
        // X轴分割（最高位）
        if ((index & 0b0100) > 0) {
            // 右部：X轴增加
            min[0] += size[0] / 2;
        } else {
            // 左部：X轴减少
            max[0] -= size[0] / 2;
        }
        
        BoundingBox childBox = new BoundingBox();
        childBox.setMin(min);
        childBox.setMax(max);
        return childBox;
    }
    
    /**
     * 计算两个包围盒的重叠比例
     */
    public static double calculateOverlapRatio(BoundingBox box1, BoundingBox box2) {
        if (box1 == null || box2 == null || 
            box1.getMin() == null || box1.getMax() == null ||
            box2.getMin() == null || box2.getMax() == null) {
            return 0.0;
        }
        
        if (!box1.intersects(box2)) {
            return 0.0;
        }
        
        // 计算重叠区域
        double overlapMinX = Math.max(box1.getMin()[0], box2.getMin()[0]);
        double overlapMinY = Math.max(box1.getMin()[1], box2.getMin()[1]);
        double overlapMinZ = Math.max(box1.getMin()[2], box2.getMin()[2]);
        
        double overlapMaxX = Math.min(box1.getMax()[0], box2.getMax()[0]);
        double overlapMaxY = Math.min(box1.getMax()[1], box2.getMax()[1]);
        double overlapMaxZ = Math.min(box1.getMax()[2], box2.getMax()[2]);
        
        // 计算重叠体积
        double overlapVolume = (overlapMaxX - overlapMinX) * 
                             (overlapMaxY - overlapMinY) * 
                             (overlapMaxZ - overlapMinZ);
        
        // 计算第一个包围盒的体积
        double box1Volume = (box1.getMax()[0] - box1.getMin()[0]) * 
                          (box1.getMax()[1] - box1.getMin()[1]) * 
                          (box1.getMax()[2] - box1.getMin()[2]);
        
        if (box1Volume <= 0) {
            return 0.0;
        }
        
        return Math.max(0, Math.min(1, overlapVolume / box1Volume));
    }
    
    /**
     * 计算包围盒的体积
     */
    public static double calculateVolume(BoundingBox box) {
        if (box == null || box.getMin() == null || box.getMax() == null) {
            return 0.0;
        }
        
        double width = box.getMax()[0] - box.getMin()[0];
        double height = box.getMax()[1] - box.getMin()[1];
        double depth = box.getMax()[2] - box.getMin()[2];
        
        return width * height * depth;
    }
    
    /**
     * 计算包围盒的中心点
     */
    public static double[] calculateCenter(BoundingBox box) {
        if (box == null || box.getMin() == null || box.getMax() == null) {
            return new double[]{0, 0, 0};
        }
        
        return new double[]{
            (box.getMin()[0] + box.getMax()[0]) / 2,
            (box.getMin()[1] + box.getMax()[1]) / 2,
            (box.getMin()[2] + box.getMax()[2]) / 2
        };
    }
    
    /**
     * 扩展包围盒以包含指定点
     */
    public static void expandBoundingBox(BoundingBox box, double x, double y, double z) {
        if (box == null) return;
        
        double[] min = box.getMin();
        double[] max = box.getMax();
        
        if (min == null || max == null) {
            box.setMin(new double[]{x, y, z});
            box.setMax(new double[]{x, y, z});
            return;
        }
        
        min[0] = Math.min(min[0], x);
        min[1] = Math.min(min[1], y);
        min[2] = Math.min(min[2], z);
        
        max[0] = Math.max(max[0], x);
        max[1] = Math.max(max[1], y);
        max[2] = Math.max(max[2], z);
    }
    
    /**
     * 合并两个包围盒
     */
    public static BoundingBox mergeBoundingBoxes(BoundingBox box1, BoundingBox box2) {
        if (box1 == null) return box2;
        if (box2 == null) return box1;
        
        BoundingBox result = new BoundingBox();
        
        if (box1.getMin() == null && box2.getMin() == null) {
            return result;
        }
        
        if (box1.getMin() == null) {
            result.setMin(box2.getMin().clone());
            result.setMax(box2.getMax().clone());
            return result;
        }
        
        if (box2.getMin() == null) {
            result.setMin(box1.getMin().clone());
            result.setMax(box1.getMax().clone());
            return result;
        }
        
        double[] min1 = box1.getMin();
        double[] max1 = box1.getMax();
        double[] min2 = box2.getMin();
        double[] max2 = box2.getMax();
        
        double[] mergedMin = {
            Math.min(min1[0], min2[0]),
            Math.min(min1[1], min2[1]),
            Math.min(min1[2], min2[2])
        };
        
        double[] mergedMax = {
            Math.max(max1[0], max2[0]),
            Math.max(max1[1], max2[1]),
            Math.max(max1[2], max2[2])
        };
        
        result.setMin(mergedMin);
        result.setMax(mergedMax);
        return result;
    }
    
    /**
     * 检查点是否在包围盒内
     */
    public static boolean isPointInBoundingBox(double x, double y, double z, BoundingBox box) {
        if (box == null || box.getMin() == null || box.getMax() == null) {
            return false;
        }
        
        return x >= box.getMin()[0] && x <= box.getMax()[0] &&
               y >= box.getMin()[1] && y <= box.getMax()[1] &&
               z >= box.getMin()[2] && z <= box.getMax()[2];
    }
    
    /**
     * 计算点到包围盒的最小距离
     */
    public static double distanceToBoundingBox(double x, double y, double z, BoundingBox box) {
        if (box == null || box.getMin() == null || box.getMax() == null) {
            return Double.MAX_VALUE;
        }
        
        // 如果点在包围盒内，距离为0
        if (isPointInBoundingBox(x, y, z, box)) {
            return 0.0;
        }
        
        // 计算到每个面的最小距离
        double dx = Math.max(box.getMin()[0] - x, Math.max(0, x - box.getMax()[0]));
        double dy = Math.max(box.getMin()[1] - y, Math.max(0, y - box.getMax()[1]));
        double dz = Math.max(box.getMin()[2] - z, Math.max(0, z - box.getMax()[2]));
        
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}