package org.example.springboot.controller;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * visible(...) 的完整真值表测试：状态 4 档 × 上传者 3 档 × 是否管理员 2 档 = 24 行。
 *
 * <p>固定 viewerId=7：uploaderId=7 是作者本人、8 是别人、null 是缺字段。
 * auditStatus：1=通过、0=下架、null=缺字段、2=未知状态。
 * 测试直接调用生产代码使用的同一个包级可见静态方法，不启动 Spring，也不复制一份“影子实现”。
 */
class DocumentControllerVisibleTest {

    @ParameterizedTest(name = "[{index}] auditStatus={0}, uploaderId={1}, isAdmin={2} → 期望 {3}")
    @CsvSource(nullValues = "null", value = {
            // 管理员：不论状态和上传者，恒可见
            "1,    7,   true, true",
            "1,    8,   true, true",
            "1,    null, true, true",
            "0,    7,   true, true",
            "0,    8,   true, true",
            "0,    null, true, true",
            "null, 7,   true, true",
            "null, 8,   true, true",
            "null, null, true, true",
            "2,    7,   true, true",
            "2,    8,   true, true",
            "2,    null, true, true",
            // 非管理员 + 公开(1)：所有人可见
            "1,    7,   false, true",
            "1,    8,   false, true",
            "1,    null,false, true",
            // 非管理员 + 已下架(0)：只有作者本人可见
            "0,    7,   false, true",
            "0,    8,   false, false",
            "0,    null,false, false",
            // 非管理员 + null：默认拒绝，只有作者本人可见
            "null, 7,   false, true",
            "null, 8,   false, false",
            "null, null,false, false",
            // 非管理员 + 未知状态(2)：同样默认拒绝，只有作者本人可见
            "2,    7,   false, true",
            "2,    8,   false, false",
            "2,    null,false, false",
    })
    void visibleTruthTable(Integer auditStatus, Integer uploaderId, boolean isAdmin, boolean expected) {
        assertEquals(expected, DocumentController.visible(auditStatus, uploaderId, 7, isAdmin));
    }
}
