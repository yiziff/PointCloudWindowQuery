package com.example.pointcloudwindowquery.model;

import lombok.Data;

@Data
public class BoundingBox {
    private double[] min;  // [xmin, ymin, zmin]
    private double[] max;  // [xmax, ymax, zmax]

    /**
     * 判断两个包围盒是否相交
     */
    public boolean intersects(BoundingBox other) {
        return !(other.max[0] < this.min[0] || other.min[0] > this.max[0] ||
                other.max[1] < this.min[1] || other.min[1] > this.max[1] ||
                other.max[2] < this.min[2] || other.min[2] > this.max[2]);
    }

    /**
     * 判断点是否在包围盒内
     */
    public boolean contains(float x, float y, float z) {
        return x >= min[0] && x <= max[0] &&
                y >= min[1] && y <= max[1] &&
                z >= min[2] && z <= max[2];
    }
}
