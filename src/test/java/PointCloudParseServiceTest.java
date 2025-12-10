import com.example.pointcloudwindowquery.model.BoundingBox;
import com.example.pointcloudwindowquery.model.PointAttribute;
import com.example.pointcloudwindowquery.model.PointCloudMetadata;
import com.example.pointcloudwindowquery.model.PointCloudWindowData;
import com.example.pointcloudwindowquery.service.FileAccessService;
import com.example.pointcloudwindowquery.service.impl.PointCloudParserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

public class PointCloudParseServiceTest {

    @Mock
    private FileAccessService fileAccessService;

    @InjectMocks
    private PointCloudParserService pointCloudParserService;

    private BoundingBox sampleWindow;
    private PointCloudMetadata sampleMetadata;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // 创建测试窗口
        sampleWindow = new BoundingBox();
        sampleWindow.setMin(new double[]{0.0, 0.0, 0.0});
        sampleWindow.setMax(new double[]{10.0, 10.0, 10.0});

        // 创建测试元数据
        sampleMetadata = new PointCloudMetadata();
        sampleMetadata.setName("test-pointcloud");
        sampleMetadata.setPoints(1000L);
        sampleMetadata.setScale(new double[]{0.01, 0.01, 0.01});
        sampleMetadata.setOffset(new double[]{0.0, 0.0, 0.0});
        sampleMetadata.setEncoding("NONE");

        // 设置元数据包围盒
        PointCloudMetadata.BoundingBox metadataBox = new PointCloudMetadata.BoundingBox();
        metadataBox.setMin(new double[]{0.0, 0.0, 0.0});
        metadataBox.setMax(new double[]{20.0, 20.0, 20.0});
        sampleMetadata.setBoundingBox(metadataBox);

        // 设置位置属性
        PointAttribute positionAttr = new PointAttribute();
        positionAttr.setName("position");
        positionAttr.setType("int32");
        positionAttr.setElementSize(4);
        positionAttr.setSize(12); // 3个int32值
        positionAttr.setScale(new double[]{0.01, 0.01, 0.01});
        positionAttr.setOffset(new double[]{0.0, 0.0, 0.0});

        sampleMetadata.setAttributes(Collections.singletonList(positionAttr));

        // 模拟层级数据
        byte[] hierarchyData = createSampleHierarchyData();
        try {
            when(fileAccessService.readFileRange(anyString(), anyLong(), anyLong())).thenReturn(hierarchyData);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // 模拟元数据文件
        String metadataJson = "{\"name\":\"test-pointcloud\",\"points\":1000,\"scale\":[0.01,0.01,0.01],\"offset\":[0.0,0.0,0.0],\"encoding\":\"NONE\",\"attributes\":[{\"name\":\"position\",\"type\":\"int32\",\"size\":12,\"elementSize\":4,\"scale\":[0.01,0.01,0.01],\"offset\":[0.0,0.0,0.0]}],\"boundingBox\":{\"min\":[0.0,0.0,0.0],\"max\":[20.0,20.0,20.0]},\"hierarchy\":{\"firstChunkSize\":22}}";
        try {
            when(fileAccessService.readFile(anyString())).thenReturn(metadataJson.getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private byte[] createSampleHierarchyData() {
        // 创建一个简单的层级数据（1个节点）
        byte[] data = new byte[22];
        // 节点类型：2（代理节点）
        data[0] = 2;
        // 子节点掩码：0（无直接子节点）
        data[1] = 0;
        // 点数：0（代理节点）
        data[2] = 0; data[3] = 0; data[4] = 0; data[5] = 0;
        // byteOffset和byteSize：0（简化处理）
        for (int i = 6; i < 22; i++) {
            data[i] = 0;
        }
        return data;
    }

    @Test
    void testCalculatePointSize() {
        // 创建属性列表
        PointAttribute posAttr = new PointAttribute();
        posAttr.setSize(12); // 3个int32值

        PointAttribute colorAttr = new PointAttribute();
        colorAttr.setSize(4); // RGBA

        List<PointAttribute> attributes = Arrays.asList(posAttr, colorAttr);

        // 测试计算点大小
        int pointSize = pointCloudParserService.calculatePointSize(attributes);
        assertEquals(16, pointSize, "点大小应该是所有属性大小的总和");
    }

    @Test
    void testCalculatePointSizeWithEmptyList() {
        // 测试空属性列表
        int pointSize = pointCloudParserService.calculatePointSize(Collections.emptyList());
        assertEquals(0, pointSize, "空属性列表的点大小应该是0");
    }

    @Test
    void testParseWindowData() {
        try {
            // 模拟没有点数据的情况
            when(fileAccessService.readFileRange(eq("test/path/octree.bin"), anyLong(), anyLong()))
                    .thenReturn(new byte[0]);

            // 调用测试方法
            PointCloudWindowData result = pointCloudParserService.parseWindowData("test/path", sampleWindow);

            // 验证结果
            assertNotNull(result, "返回的窗口数据不应为null");
            assertEquals(0, result.getTotalPoints(), "没有点数据时点数应为0");
            assertNotNull(result.getActualBounds(), "实际边界不应为null");
        } catch (Exception e) {
            fail("测试失败，抛出了异常: " + e.getMessage());
        }
    }

    @Test
    void testParseWindowDataWithInvalidPath() throws IOException {
        // 模拟文件读取失败
        when(fileAccessService.readFile(anyString())).thenThrow(new RuntimeException("文件不存在"));

        // 验证异常
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            pointCloudParserService.parseWindowData("invalid/path", sampleWindow);
        });

        assertTrue(exception.getMessage().contains("点云解析失败"),
                "异常信息应包含点云解析失败");
    }

    @Test
    void testParseWindowDataWithNullWindow() {
        BoundingBox box1 = new BoundingBox();
        box1.setMin(new double[]{0,0,0});
        box1.setMax(new double[]{10,10,10});
        // 验证空窗口处理
        RuntimeException exception = assertThrows(NullPointerException.class, () -> {
            pointCloudParserService.parseWindowData("test/path",null );
        });

        assertNotNull(exception, "空窗口应抛出异常");
    }

    // 可以根据需要添加更多测试方法
    // 例如测试不同的节点类型、不同的编码格式、边界情况等
}
