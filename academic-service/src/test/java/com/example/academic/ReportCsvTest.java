package com.example.academic;
import com.example.academic.common.*;import java.math.BigDecimal;import java.nio.charset.StandardCharsets;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class ReportCsvTest {
 @Test void preservesVietnameseQuotesNewlinesAndNumericSigns(){String s=new String(new ReportCsv().row("Nguyễn An","a\"b","hai\ndòng",new BigDecimal("-40.00"),null).bytes(),StandardCharsets.UTF_8);assertTrue(s.startsWith("\uFEFF"));assertTrue(s.contains("\"a\"\"b\""));assertTrue(s.contains("\"hai\ndòng\""));assertTrue(s.contains("\"-40.00\""));assertTrue(s.endsWith("\r\n"));}
 @Test void untrustedFormulaTextCannotBecomeSpreadsheetFormula(){String s=new String(new ReportCsv().row("=1+1"," \t@SUM(1)","+84912345678","-cmd",-40).bytes(),StandardCharsets.UTF_8);assertTrue(s.contains("\"'=1+1\""));assertTrue(s.contains("\"' \t@SUM(1)\""));assertTrue(s.contains("\"'+84912345678\""));assertTrue(s.contains("\"'-cmd\""));assertTrue(s.contains("\"-40\""));}
 @Test void responseIsAnUncachedAttachment(){var r=new ReportCsv().row("Tên","An").response("report.csv");assertEquals("no-store",r.getHeaders().getCacheControl());assertTrue(r.getHeaders().getContentDisposition().isAttachment());assertEquals("nosniff",r.getHeaders().getFirst("X-Content-Type-Options"));assertEquals(StandardCharsets.UTF_8,r.getHeaders().getContentType().getCharset());}
 @Test void refusesOversizeBeforeSendingPartialAttachment(){var csv=new ReportCsv();assertThrows(ApiException.class,()->csv.row("x".repeat(ReportCsv.MAX_BYTES)));}
}
