package com.example.academic.common;

import com.example.academic.security.*;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import org.springframework.http.*;

/** Bounded, buffered CSV: failures return JSON before any partial attachment is sent. */
public final class ReportCsv {
 public static final int MAX_ROWS=20000,MAX_BYTES=16*1024*1024;
 private final ByteArrayOutputStream out=new ByteArrayOutputStream();
 public ReportCsv(){out.writeBytes(new byte[]{(byte)0xef,(byte)0xbb,(byte)0xbf});}
 public ReportCsv row(Object... values){var line=new StringBuilder();for(int i=0;i<values.length;i++){if(i>0)line.append(',');Object v=values[i];String text=v==null?"":v instanceof BigDecimal b?b.toPlainString():v.toString();if(!(v instanceof Number)&&text.matches("(?s)^[\\s\\p{Cc}]*[=+@-].*"))text="'"+text;line.append('"').append(text.replace("\"","\"\"")).append('"');}line.append("\r\n");byte[] data=line.toString().getBytes(StandardCharsets.UTF_8);if((long)out.size()+data.length>MAX_BYTES)throw ApiException.bad("Tệp vượt 16 MB; hãy thu hẹp bộ lọc trước khi xuất");out.writeBytes(data);return this;}
 public ReportCsv metadata(String title,Long branchId,boolean allAssigned,Long courseId){var u=Users.current();Long selected=branchId==null&&u.role()==Role.ADMIN&&!allAssigned?u.branchId():branchId;String scope=selected!=null?"Chi nhánh #"+selected:allAssigned&&u.role()==Role.ADMIN?"Các chi nhánh được giao: "+u.branchIds():"Toàn hệ thống";return row("Báo cáo",title).row("Phạm vi",scope).row("Khóa học",courseId==null?"Tất cả":courseId).row("Tạo lúc",OffsetDateTime.now(BusinessTime.ZONE)).row("Múi giờ",BusinessTime.ZONE.getId());}
 public byte[] bytes(){return out.toByteArray();}
 public ResponseEntity<byte[]> response(String filename){return ResponseEntity.ok().contentType(new MediaType("text","csv",StandardCharsets.UTF_8)).cacheControl(CacheControl.noStore()).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(filename).build().toString()).header("X-Content-Type-Options","nosniff").body(bytes());}
}
