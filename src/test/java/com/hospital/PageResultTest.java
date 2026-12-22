package com.hospital;

import com.hospital.util.PageResult;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 分页对象单元测试：总页数、越界页码、区间展示。
 */
public class PageResultTest {

    @Test
    public void 总页数应向上取整() {
        PageResult<String> page = new PageResult<String>(1, 10, 25, Arrays.asList("a"));
        assertEquals(3, page.getTotalPages());
        assertEquals(1, page.getStartRow());
        assertEquals(10, page.getEndRow());
        assertTrue(page.isHasNext());
        assertFalse(page.isHasPrev());
    }

    @Test
    public void 超出范围的页码应被收敛到最后一页() {
        PageResult<String> page = new PageResult<String>(99, 10, 25, Arrays.asList("a"));
        assertEquals(3, page.getPageNo());
        assertEquals(21, page.getStartRow());
        assertEquals(25, page.getEndRow());
    }

    @Test
    public void 空结果应为第一页且总页数为1() {
        PageResult<String> page = PageResult.empty(5, 10);
        assertEquals(0, page.getTotal());
        assertEquals(1, page.getTotalPages());
        assertEquals(1, page.getPageNo());
        assertTrue(page.isEmpty());
        assertEquals(0, page.getStartRow());
    }
}
