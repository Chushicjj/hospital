package com.hospital;

import com.hospital.util.JsonUtil;
import org.junit.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * JSON 序列化单元测试：重点验证转义，避免返回体被注入内容破坏。
 */
public class JsonUtilTest {

    @Test
    public void 字符串应正确转义() {
        assertEquals("\"a\\\"b\"", JsonUtil.toJson("a\"b"));
        assertTrue(JsonUtil.toJson("<script>").contains("\\u003c"));
        assertEquals("\"line\\nbreak\"", JsonUtil.toJson("line\nbreak"));
    }

    @Test
    public void 集合与映射应输出合法结构() {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("success", true);
        map.put("count", 3);
        map.put("tags", Arrays.asList("a", "b"));
        assertEquals("{\"success\":true,\"count\":3,\"tags\":[\"a\",\"b\"]}", JsonUtil.toJson(map));
    }

    @Test
    public void 空值应输出null() {
        assertEquals("null", JsonUtil.toJson(null));
    }

    @Test
    public void 基本类型数组也应正常序列化() {
        assertEquals("[1,2,3]", JsonUtil.toJson(new int[]{1, 2, 3}));
        assertEquals("[true,false]", JsonUtil.toJson(new boolean[]{true, false}));
    }
}
