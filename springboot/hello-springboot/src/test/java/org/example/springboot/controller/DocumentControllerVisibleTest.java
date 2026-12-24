package org.example.springboot.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.example.springboot.controller.DocumentController.visible;

public class DocumentControllerVisibleTest {

    // 管理员：已下架、他人上传 → 可见
    @Test
    void isVisible_returnsTrue() {
        assertTrue(visible(0, 8, 7, true));
    }

    // 管理员：审核通过、本人上传 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument() {
        assertTrue(DocumentController.visible(1, 7, 7, true));
    }

    // 管理员：审核通过、他人上传 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument1() {
        assertTrue(DocumentController.visible(1, 8, 7, true));
    }

    // 管理员：审核通过、上传者为空 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument2() {
        assertTrue(DocumentController.visible(1, null, 7, true));
    }

    // 管理员：已下架、本人上传 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument3() {
        assertTrue(DocumentController.visible(0, 7, 7, true));
    }

    // 管理员：已下架、上传者为空 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument4() {
        assertTrue(DocumentController.visible(0, null, 7, true));
    }

    // 管理员：审核缺失、本人上传 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument5() {
        assertTrue(DocumentController.visible(null, 7, 7, true));
    }

    // 管理员：审核缺失、他人上传 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument6() {
        assertTrue(DocumentController.visible(null, 8, 7, true));
    }

    // 管理员：审核缺失、上传者为空 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument7() {
        assertTrue(DocumentController.visible(null, null, 7, true));
    }

    // 管理员：未知审核值、本人上传 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument8() {
        assertTrue(DocumentController.visible(2, 7, 7, true));
    }

    // 管理员：未知审核值、他人上传 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument9() {
        assertTrue(DocumentController.visible(2, 8, 7, true));
    }

    // 管理员：未知审核值、上传者为空 → 可见
    @Test
    void adminCanViewOthersUnapprovedDocument10() {
        assertTrue(DocumentController.visible(2, null, 7, true));
    }

    // 非管理员：审核通过、本人上传 → 可见
    @Test
    void nonAdminCanViewOwnApprovedDocument() {
        assertTrue(DocumentController.visible(1, 7, 7, false));
    }

    // 非管理员：审核通过、他人上传 → 可见
    @Test
    void nonAdminCanViewOthersApprovedDocument() {
        assertTrue(DocumentController.visible(1, 8, 7, false));
    }

    // 非管理员：审核通过、上传者为空 → 可见
    @Test
    void nonAdminCanViewApprovedDocumentWithNullUploader() {
        assertTrue(DocumentController.visible(1, null, 7, false));
    }

    // 非管理员：已下架、本人上传 → 可见
    @Test
    void nonAdminCanViewOwnUnapprovedDocument() {
        assertTrue(DocumentController.visible(0, 7, 7, false));
    }

    // 非管理员：已下架、他人上传 → 不可见
    @Test
    void nonAdminCannotViewOthersUnapprovedDocument() {
        assertFalse(DocumentController.visible(0, 8, 7, false));
    }

    // 非管理员：已下架、上传者为空 → 不可见
    @Test
    void nonAdminCannotViewUnapprovedDocumentWithNullUploader() {
        assertFalse(DocumentController.visible(0, null, 7, false));
    }

    // 非管理员：审核缺失、本人上传 → 可见
    @Test
    void nonAdminCanViewOwnDocumentWithNullAuditStatus() {
        assertTrue(DocumentController.visible(null, 7, 7, false));
    }

    // 非管理员：审核缺失、他人上传 → 不可见
    @Test
    void nonAdminCannotViewOthersDocumentWithNullAuditStatus() {
        assertFalse(DocumentController.visible(null, 8, 7, false));
    }

    // 非管理员：审核缺失、上传者为空 → 不可见
    @Test
    void nonAdminCannotViewDocumentWithNullAuditStatusAndNullUploader() {
        assertFalse(DocumentController.visible(null, null, 7, false));
    }

    // 非管理员：未知审核值、本人上传 → 可见
    @Test
    void nonAdminCanViewOwnDocumentWithUnknownAuditStatus() {
        assertTrue(DocumentController.visible(2, 7, 7, false));
    }

    // 非管理员：未知审核值、他人上传 → 不可见
    @Test
    void nonAdminCannotViewOthersDocumentWithUnknownAuditStatus() {
        assertFalse(DocumentController.visible(2, 8, 7, false));
    }

    // 非管理员：未知审核值、上传者为空 → 不可见
    @Test
    void nonAdminCannotViewDocumentWithUnknownAuditStatusAndUploader() {
        assertFalse(DocumentController.visible(2, null, 7, false));
    }
}
