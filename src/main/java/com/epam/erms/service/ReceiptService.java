package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.*;
import com.epam.erms.repository.*;
import com.epam.erms.security.CurrentUser;
import java.io.IOException;
import java.time.Clock;
import java.util.Arrays;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class ReceiptService {
    static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    private final ReceiptRepository receipts;
    private final LineItemRepository items;
    private final ClaimAccess access;
    private final AuditService audit;
    private final Clock clock;

    public ReceiptService(ReceiptRepository receipts, LineItemRepository items, ClaimAccess access,
            AuditService audit, Clock clock) {
        this.receipts = receipts;
        this.items = items;
        this.access = access;
        this.audit = audit;
        this.clock = clock;
    }

    public ReceiptInfo attach(CurrentUser me, Long claimId, Long itemId, MultipartFile file) {
        Claim claim = access.editable(me, claimId);
        items.findById(itemId).filter(i -> i.claimId.equals(claimId))
                .orElseThrow(() -> ApiException.notFound("Line item"));
        if (file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("File must be between 1 byte and 5 MB");
        }
        Receipt r = new Receipt();
        try {
            r.content = file.getBytes();
        } catch (IOException ex) {
            throw ApiException.badRequest("File could not be read");
        }
        r.contentType = detectType(r.content);
        r.lineItemId = itemId;
        r.fileName = safeName(file.getOriginalFilename());
        r.fileSize = r.content.length;
        r.uploadedAt = clock.instant();
        receipts.save(r);
        claim.updatedAt = clock.instant();
        audit.record(me, Role.EMPLOYEE, "CLAIM", claimId, "RECEIPT_ADD", null, "receipt=" + r.id, null);
        return new ReceiptInfo(r.id, r.lineItemId, r.fileName, r.contentType, r.fileSize);
    }

    @Transactional(readOnly = true)
    public Receipt get(CurrentUser me, Long receiptId) {
        Receipt r = find(receiptId);
        access.viewable(me, claimIdOf(r));
        return r;
    }

    public void remove(CurrentUser me, Long receiptId) {
        Receipt r = find(receiptId);
        Claim claim = access.editable(me, claimIdOf(r));
        receipts.delete(r);
        claim.updatedAt = clock.instant();
        audit.record(me, Role.EMPLOYEE, "CLAIM", claim.id, "RECEIPT_REMOVE", "receipt=" + receiptId, null, null);
    }

    private Receipt find(Long id) {
        return receipts.findById(id).orElseThrow(() -> ApiException.notFound("Receipt"));
    }

    private Long claimIdOf(Receipt r) {
        return items.findById(r.lineItemId).orElseThrow(() -> ApiException.notFound("Line item")).claimId;
    }

    /** Type is determined from the file header, never the extension. */
    static String detectType(byte[] content) {
        if (startsWith(content, PDF)) {
            return "application/pdf";
        }
        if (startsWith(content, PNG)) {
            return "image/png";
        }
        if (startsWith(content, JPG)) {
            return "image/jpeg";
        }
        throw ApiException.badRequest("Unsupported file type");
    }

    private static boolean startsWith(byte[] content, byte[] magic) {
        return content.length >= magic.length && Arrays.equals(content, 0, magic.length, magic, 0, magic.length);
    }

    static String safeName(String original) {
        String name = original == null ? "" : original.substring(Math.max(original.lastIndexOf('/'),
                original.lastIndexOf('\\')) + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        if (name.isBlank()) {
            return "receipt";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }
}
