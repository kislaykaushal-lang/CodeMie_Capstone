package com.epam.erms.web;

import com.epam.erms.domain.Receipt;
import com.epam.erms.repository.ReceiptInfo;
import com.epam.erms.security.CurrentUser;
import com.epam.erms.service.ReceiptService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class ReceiptController {
    private final ReceiptService receipts;

    public ReceiptController(ReceiptService receipts) {
        this.receipts = receipts;
    }

    @PostMapping(value = "/claims/{claimId}/line-items/{itemId}/receipts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReceiptInfo attach(@AuthenticationPrincipal CurrentUser me, @PathVariable Long claimId,
            @PathVariable Long itemId, @RequestParam("file") MultipartFile file) {
        return receipts.attach(me, claimId, itemId, file);
    }

    @GetMapping("/receipts/{id}")
    public ResponseEntity<byte[]> get(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        Receipt r = receipts.get(me, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(r.contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(r.fileName).build().toString())
                .body(r.content);
    }

    @DeleteMapping("/receipts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        receipts.remove(me, id);
    }
}
