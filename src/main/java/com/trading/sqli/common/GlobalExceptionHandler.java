package com.trading.sqli.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 【職責】將未預期例外轉成 RFC 7807 ProblemDetail，避免堆疊外洩。
 * <p>【技巧】SQL 錯誤訊息可能含語法細節；對外只回簡短 detail。
 * <p>【概念】Sensitive Data Exposure 的最小防禦：錯誤回應不回堆疊。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 【職責】處理查詢／執行期失敗。
     *
     * @param ex 例外
     * @return 500 ProblemDetail
     */
    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleIllegalState(IllegalStateException ex) {
        ProblemDetail detail = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        detail.setTitle("Query failed");
        detail.setDetail("Database query could not be completed.");
        return detail;
    }
}
