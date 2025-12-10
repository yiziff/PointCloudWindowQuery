package com.example.pointcloudwindowquery.model;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;


    @Data
    public class PointData {
        private float[] position;           // 位置坐标 [x, y, z]
        private byte[] rgba;               // 颜色值 [r, g, b, a]
        private float[] normal;            // 法向量 [nx, ny, nz]
        private Map<String, Object> otherAttributes; // 其他属性

        public PointData() {
            this.otherAttributes = new HashMap<>();
        }

        /**
         * 获取点的X坐标
         */
        public float getX() {
            return position != null && position.length > 0 ? position[0] : 0;
        }

        /**
         * 获取点的Y坐标
         */
        public float getY() {
            return position != null && position.length > 1 ? position[1] : 0;
        }

        /**
         * 获取点的Z坐标
         */
        public float getZ() {
            return position != null && position.length > 2 ? position[2] : 0;
        }
}
