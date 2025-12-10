package com.example.pointcloudwindowquery.service.impl;

import com.example.pointcloudwindowquery.service.FileAccessService;

import com.example.pointcloudwindowquery.Utils.AttributeDecoder;
import com.example.pointcloudwindowquery.Utils.ByteBufferParser;
import com.example.pointcloudwindowquery.Utils.GeometryUtils;
import com.example.pointcloudwindowquery.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.util.*;

@Slf4j
@Service
public class PointCloudParserService {

    @Autowired
    private FileAccessService fileAccessService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 解析窗口内的点云数据
     */
    public PointCloudWindowData parseWindowData(String dataPath, BoundingBox window) {
        log.info("开始解析点云数据，路径: {}, 窗口: {}", dataPath, window);
        // 在调用parseWindowData之前添加
        log.info("传入的窗口范围: min[{}, {}, {}] - max[{}, {}, {}]",
                window.getMin()[0], window.getMin()[1], window.getMin()[2],
                window.getMax()[0], window.getMax()[1], window.getMax()[2]);


        try {
            // 1. 加载元数据
            PointCloudMetadata metadata = loadMetadata(dataPath + "/metadata.json");
            log.info("元数据加载成功: {} ({} 个点)", metadata.getName(), metadata.getPoints());
            log.info("元数据 offset: {}, scale: {}", 
                    metadata.getOffset() != null ? java.util.Arrays.toString(metadata.getOffset()) : "null",
                    metadata.getScale() != null ? java.util.Arrays.toString(metadata.getScale()) : "null");
            log.info("元数据包围盒: min[{}, {}, {}] - max[{}, {}, {}]",
                    metadata.getBoundingBox().getMin()[0], metadata.getBoundingBox().getMin()[1], metadata.getBoundingBox().getMin()[2],
                    metadata.getBoundingBox().getMax()[0], metadata.getBoundingBox().getMax()[1], metadata.getBoundingBox().getMax()[2]);

            // 2. 构建八叉树结构
            OctreeNode root = buildOctreeStructure(metadata, dataPath);
            log.info("八叉树结构构建完成");

            // 3. 递归加载窗口内节点数据
            loadWindowNodes(root, window, dataPath, metadata);
            log.info("窗口节点数据加载完成");

            // 4. 提取和返回窗口数据
            PointCloudWindowData result = extractWindowData(root, metadata);
            log.info("窗口数据提取完成，总点数: {}", result.getTotalPoints());

            return result;

        } catch (Exception e) {
            log.error("点云解析失败", e);
            throw new RuntimeException("点云解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 加载元数据文件
     */
    private PointCloudMetadata loadMetadata(String metadataPath) {
        try {
            log.debug("加载元数据文件: {}", metadataPath);
            byte[] metadataBytes = fileAccessService.readFile(metadataPath);
            return objectMapper.readValue(metadataBytes, PointCloudMetadata.class);
        } catch (Exception e) {
            throw new RuntimeException("加载元数据失败: " + metadataPath, e);
        }
    }

    /**
     * 构建八叉树结构
     */
    private OctreeNode buildOctreeStructure(PointCloudMetadata metadata, String dataPath) {
        log.debug("开始构建八叉树结构");

        // 创建根节点
        OctreeNode root = new OctreeNode();
        root.setName("r");
        root.setLevel(0);
        root.setNodeType(2); // 代理节点
        root.setHierarchyByteOffset(0L);
        root.setHierarchyByteSize(metadata.getHierarchy().getFirstChunkSize());
        root.setSpacing(metadata.getSpacing());

        // 设置根节点的包围盒（注意：真实数据中的boundingBox已经是实际坐标）
        BoundingBox bbox = new BoundingBox();
        bbox.setMin(metadata.getBoundingBox().getMin());
        bbox.setMax(metadata.getBoundingBox().getMax());
        root.setBoundingBox(bbox);

        log.debug("根节点创建完成: {}", root.getName());
        return root;
    }

    /**
     * 计算每个点的大小
     */
    public int calculatePointSize(List<PointAttribute> attributes) {
        return attributes.stream().mapToInt(PointAttribute::getSize).sum();
    }

    /**
     * 递归加载窗口内节点数据
     */
    private void loadWindowNodes(OctreeNode node, BoundingBox window,
                                 String dataPath, PointCloudMetadata metadata) {

        // 检查节点是否与窗口相交
        if (node.getBoundingBox() == null) {
            log.warn("节点 {} 的包围盒为null，跳过", node.getName());
            return;
        }

        if (!node.getBoundingBox().intersects(window)) {
            log.debug("节点 {} 与窗口不相交，跳过", node.getName());
            return;
        }

        log.debug("处理节点 {}: 类型={}, 包围盒=[{},{},{}]-[{},{},{}], byteSize={}, numPoints={}",
                node.getName(), node.getNodeType(),
                node.getBoundingBox().getMin()[0], node.getBoundingBox().getMin()[1], node.getBoundingBox().getMin()[2],
                node.getBoundingBox().getMax()[0], node.getBoundingBox().getMax()[1], node.getBoundingBox().getMax()[2],
                node.getByteSize(), node.getNumPoints());

        try {
            // 如果是代理节点，加载层级信息
            if (node.getNodeType() == 2 && !node.isHierarchyLoaded()) {
                log.debug("加载代理节点 {} 的层级数据", node.getName());
                loadHierarchyData(node, dataPath);
                node.setHierarchyLoaded(true);
            }

            // 加载当前节点的点数据
            if (node.getByteSize() > 0) {
                log.debug("加载节点 {} 的点数据，byteSize={}, numPoints={}", 
                        node.getName(), node.getByteSize(), node.getNumPoints());
                loadNodePointData(node, dataPath, metadata, window);
            } else {
                log.debug("节点 {} 没有点数据 (byteSize=0)", node.getName());
            }

            // 递归处理子节点
            if (node.getChildren() != null) {
                int childCount = 0;
                for (OctreeNode child : node.getChildren()) {
                    if (child != null) {
                        childCount++;
                        loadWindowNodes(child, window, dataPath, metadata);
                    }
                }
                log.debug("节点 {} 有 {} 个子节点", node.getName(), childCount);
            }

        } catch (Exception e) {
            log.error("加载节点 {} 数据失败", node.getName(), e);
        }
    }

    /**
     * 加载层级数据
     */
    private void loadHierarchyData(OctreeNode node, String dataPath) {
        try {
            String hierarchyPath = dataPath + "/hierarchy.bin";// hierarchy.bin 文件路径
            long start = node.getHierarchyByteOffset();
            long end = start + node.getHierarchyByteSize() - 1;

            byte[] hierarchyData = fileAccessService.readFileRange(hierarchyPath, start, end);
            parseHierarchyBinary(node, hierarchyData);

        } catch (Exception e) {
            throw new RuntimeException("加载层级数据失败: " + node.getName(), e);
        }
    }

    /**
     * 解析层级二进制数据
     */
    private void parseHierarchyBinary(OctreeNode node, byte[] data) {
        ByteBufferParser parser = new ByteBufferParser(data);
        int bytesPerNode = 22;
        int numNodes = data.length / bytesPerNode;

        OctreeNode[] nodes = new OctreeNode[numNodes];
        nodes[0] = node;
        int nodePos = 1;

        for (int i = 0; i < numNodes; i++) {
            OctreeNode currentNode = nodes[i];
//将hierarchy.bin文件中的节点信息解析为OctreeNode对象
            byte type = (byte) parser.getUint8();
            byte childMask = (byte) parser.getUint8();
            int numPoints = parser.getInt32();
            long byteOffset = parser.getInt64();
            long byteSize = parser.getInt64();

            // 设置节点类型
            currentNode.setNodeType(type);

            // 设置节点属性
            if (type == 2) {
                // 代理节点：byteOffset 和 byteSize 指向层级数据
                currentNode.setHierarchyByteOffset(byteOffset);
                currentNode.setHierarchyByteSize(byteSize);
                currentNode.setNumPoints(numPoints);
                // 代理节点没有点数据，所以 byteSize 应该为 0
                currentNode.setByteOffset(0);
                currentNode.setByteSize(0);
            } else {
                // 普通节点：byteOffset 和 byteSize 指向点数据
                currentNode.setByteOffset(byteOffset);
                currentNode.setByteSize(byteSize);
                currentNode.setNumPoints(numPoints);
            }

            // 代理节点也需要创建子节点（如果 childMask 不为 0）
            // 因为代理节点包含子节点的层级信息

            // 创建子节点
            for (int childIndex = 0; childIndex < 8; childIndex++) {
                if (((1 << childIndex) & childMask) != 0) {
                    String childName = currentNode.getName() + childIndex;
                    BoundingBox childBBox = GeometryUtils.createChildBoundingBox(
                            currentNode.getBoundingBox(), childIndex);

                    OctreeNode child = new OctreeNode();
                    child.setName(childName);
                    child.setBoundingBox(childBBox);
                    child.setSpacing(currentNode.getSpacing() / 2);
                    child.setLevel(currentNode.getLevel() + 1);
                    child.setParent(currentNode);

                    currentNode.addChild(childIndex, child);
                    if (nodePos < nodes.length) {
                        nodes[nodePos++] = child;
                    }
                }
            }
        }
    }

    /**
     * 加载节点点数据
     */
    private void loadNodePointData(OctreeNode node, String dataPath,
                                   PointCloudMetadata metadata, BoundingBox window) {
        try {
            String octreePath = dataPath + "/octree.bin";
            byte[] pointData = fileAccessService.readFileRange(
                    octreePath, node.getByteOffset(),
                    node.getByteOffset() + node.getByteSize() - 1);

            // 如果是压缩数据，先解压
            if ("BROTLI".equalsIgnoreCase(metadata.getEncoding())) {
                pointData = decompressData(pointData);
            }

            // 解析点数据
            List<PointData> points = parsePointData(pointData, metadata,
                    node.getNumPoints(), window);
            node.setWindowPoints(points);
            log.debug("节点 {} 解析了 {} 个点，窗口过滤后剩余 {} 个点", 
                    node.getName(), node.getNumPoints(), points.size());

        } catch (Exception e) {
            throw new RuntimeException("加载点数据失败: " + node.getName(), e);
        }
    }

    /**
     * 数据解压
     */


    private byte[] decompressData(byte[] compressedData) {
        // 这里实现Brotli解压逻辑
        // 暂时直接返回，假设数据未压缩
        return compressedData;
    }

    /**
     * 解析点数据并过滤
     */
    private List<PointData> parsePointData(byte[] pointData, PointCloudMetadata metadata,
                                           long expectedPoints, BoundingBox window) {
        List<PointData> filteredPoints = new ArrayList<>();
        ByteBufferParser parser = new ByteBufferParser(pointData);

        List<PointAttribute> attributes = metadata.getAttributes();
        int pointSize = calculatePointSize(attributes);
        int maxPoints = Math.min((int) expectedPoints, pointData.length / pointSize);

        // 查找位置属性
        PointAttribute positionAttr = attributes.stream()
                .filter(attr -> "position".equals(attr.getName()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("未找到位置属性"));

        int parsedCount = 0;
        int inWindowCount = 0;
        
        for (int i = 0; i < maxPoints; i++) {
            int startPos = i * pointSize;
            parser.position(startPos);

            try {
                PointData point = parseSinglePoint(parser, attributes, positionAttr,
                        metadata.getScale(), metadata.getOffset());
                parsedCount++;

                // 检查点是否在窗口内
                boolean inWindow = window.contains((float) point.getX(), (float) point.getY(), (float) point.getZ());
                if (inWindow) {
                    filteredPoints.add(point);
                    inWindowCount++;
                    // 记录前几个点的坐标用于调试
                    if (inWindowCount <= 3) {
                        log.debug("点 {} 在窗口内: ({}, {}, {})", inWindowCount, 
                                point.getX(), point.getY(), point.getZ());
                    }
                } else if (parsedCount <= 3) {
                    // 记录前几个不在窗口内的点的坐标用于调试
                    log.debug("点 {} 不在窗口内: ({}, {}, {}), 窗口范围: [{},{},{}]-[{},{},{}]", 
                            parsedCount, point.getX(), point.getY(), point.getZ(),
                            window.getMin()[0], window.getMin()[1], window.getMin()[2],
                            window.getMax()[0], window.getMax()[1], window.getMax()[2]);
                }

            } catch (Exception e) {
                log.warn("解析点数据失败，位置: {}, 已解析: {}, 在窗口内: {}", 
                        startPos, parsedCount, inWindowCount, e);
                break;
            }
        }

        log.debug("节点解析完成: 期望点数={}, 实际解析={}, 在窗口内={}", 
                expectedPoints, parsedCount, inWindowCount);
        
        return filteredPoints;
    }

    /**
     * 解析单个点数据
     */
    private PointData parseSinglePoint(ByteBufferParser parser, List<PointAttribute> attributes,
                                       PointAttribute positionAttr,
                                       double[] globalScale, double[] globalOffset) {
        PointData point = new PointData();

        for (PointAttribute attr : attributes) {
            String name = attr.getName();
            int size = attr.getSize();

            switch (name) {
                case "position":
                    // 位置需要特殊处理（3个分量）
                    long x = readEncodedValue(parser, attr.getType(), attr.getElementSize());
                    long y = readEncodedValue(parser, attr.getType(), attr.getElementSize());
                    long z = readEncodedValue(parser, attr.getType(), attr.getElementSize());

                    double[] position = AttributeDecoder.decodePosition(
                            positionAttr, x, y, z, globalScale, globalOffset);
                    point.setPosition(new float[]{
                            (float) position[0],
                            (float) position[1],
                            (float) position[2]
                    });
                    break;

                default:
                    // 其他属性
                    long value = readEncodedValue(parser, attr.getType(), size);
                    double decodedValue = AttributeDecoder.decodeAttributeValue(attr, value);
                    point.getOtherAttributes().put(name, decodedValue);
                    break;
            }
        }

        return point;
    }

    /**
     * 读取编码值
     */
    private long readEncodedValue(ByteBufferParser parser, String type, int size) {
        switch (type.toLowerCase()) {
            case "int32":
            case "uint32":
                return parser.getInt32() & 0xFFFFFFFFL;

            case "uint16":
                // 修复：正确读取2个字节的uint16值
                int byte1 = parser.getUint8();
                int byte2 = parser.getUint8();
                return (byte2 << 8) | byte1;  // 小端序

            case "uint8":
                return parser.getUint8() & 0xFFL;

            case "int16":
                // 修复：正确读取2个字节的int16值
                byte1 = parser.getUint8();
                byte2 = parser.getUint8();
                short value = (short)((byte2 << 8) | byte1);  // 小端序
                return value;

            case "double":
                return Double.doubleToRawLongBits(parser.getFloat()); // 简化处理

            case "float":
                return Float.floatToRawIntBits(parser.getFloat());

            default:
                throw new IllegalArgumentException("不支持的数据类型: " + type);
        }
    }

    /**
     * 提取窗口数据
     */
    private PointCloudWindowData extractWindowData(OctreeNode root, PointCloudMetadata metadata) {
        List<PointData> allPoints = collectPointsFromTree(root);

        PointCloudWindowData result = new PointCloudWindowData();
        result.setTotalPoints(allPoints.size());
        result.setActualBounds(calculateActualBounds(allPoints));
        result.setPointData(convertToBinary(allPoints, metadata));
        result.setMetadata(createMetadata(allPoints, metadata));

        return result;
    }

    /**
     * 收集所有点数据
     */
    private List<PointData> collectPointsFromTree(OctreeNode node) {
        List<PointData> points = new ArrayList<>();

        if (node.getWindowPoints() != null && !node.getWindowPoints().isEmpty()) {
            points.addAll(node.getWindowPoints());
            log.info("节点 {} 收集到 {} 个点", node.getName(), node.getWindowPoints().size());
        }

        if (node.getChildren() != null) {
            for (OctreeNode child : node.getChildren()) {
                if (child != null) {
                    List<PointData> childPoints = collectPointsFromTree(child);
                    points.addAll(childPoints);
                }
            }
        }

        return points;
    }

    /**
     * 计算实际边界
     */
    private BoundingBox calculateActualBounds(List<PointData> points) {
        if (points.isEmpty()) {
            return new BoundingBox();
        }

        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;

        for (PointData point : points) {
            minX = Math.min(minX, point.getX());
            minY = Math.min(minY, point.getY());
            minZ = Math.min(minZ, point.getZ());
            maxX = Math.max(maxX, point.getX());
            maxY = Math.max(maxY, point.getY());
            maxZ = Math.max(maxZ, point.getZ());
        }

        BoundingBox bounds = new BoundingBox();
        bounds.setMin(new double[]{minX, minY, minZ});
        bounds.setMax(new double[]{maxX, maxY, maxZ});
        return bounds;
    }

    /**
     * 转换为二进制格式
     */
    private byte[] convertToBinary(List<PointData> points, PointCloudMetadata metadata) {
        // 简化的二进制格式：每个点包含位置(12字节)
        int pointSize = 12; // x, y, z 各4字节
        ByteBuffer buffer = java.nio.ByteBuffer.allocate(points.size() * pointSize);
        buffer.order(java.nio.ByteOrder.LITTLE_ENDIAN);

        for (PointData point : points) {
            buffer.putFloat(point.getX());
            buffer.putFloat(point.getY());
            buffer.putFloat(point.getZ());
        }

        return buffer.array();
    }

    /**
     * 创建元数据
     */
    private Map<String, Object> createMetadata(List<PointData> points, PointCloudMetadata originalMetadata) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("totalPoints", points.size());
        metadata.put("originalName", originalMetadata.getName());
        metadata.put("attributes", Arrays.asList("position")); // 简化，只包含位置
        return metadata;
    }
}
