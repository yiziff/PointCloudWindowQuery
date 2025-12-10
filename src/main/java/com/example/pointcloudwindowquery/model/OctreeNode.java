package com.example.pointcloudwindowquery.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
@Data
public class OctreeNode {
    private String name;                    // 节点名称，如 "r", "r0", "r1"等
    private int level;                      // 节点层级，根节点为0
    private int nodeType;                   // 节点类型：0=普通节点, 2=代理节点
    private long numPoints;                 // 节点包含的点数量
    private long byteOffset;               // 在octree.bin中的偏移量
    private long byteSize;                  // 在octree.bin中的数据大小
    private long hierarchyByteOffset;      // 在hierarchy.bin中的偏移量
    private long hierarchyByteSize;        // 在hierarchy.bin中的数据大小
    private BoundingBox boundingBox;       // 节点的空间包围盒
    private double spacing;                // 节点间距
    private OctreeNode[] children;         // 8个子节点
    private OctreeNode parent;              // 父节点
    private boolean loaded = false;         // 是否已加载点数据
    private boolean hierarchyLoaded = false; // 是否已加载层级数据

    // 窗口过滤后的点数据（临时存储）
    private transient List<PointData> windowPoints;

    public OctreeNode() {
        this.children = new OctreeNode[8];  // 八叉树，最多8个子节点
        this.windowPoints = new ArrayList<>();
    }

    /**
     * 添加子节点
     */
    public void addChild(int index, OctreeNode child) {
        if (index >= 0 && index < 8) {
            children[index] = child;
            child.setParent(this);
        }
    }
    @Override
    public String toString() {
        return "OctreeNode{" +
                "name='" + name + '\'' +
                ", level=" + level +
                ", nodeType=" + nodeType +
                ", boundingBox=" + boundingBox +
                ", parent=" + (parent != null ? parent.getName() : "null") +  // 只打印父节点名称，不递归
                '}';
    }

    /**
     * 判断是否是叶节点
     */
    public boolean isLeaf() {
        for (OctreeNode child : children) {
            if (child != null) return false;
        }
        return true;
    }
}
