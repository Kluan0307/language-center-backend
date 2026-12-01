package com.example.finance.stats;
import com.example.finance.common.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/v1/finance/reports/debt") @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
public class DebtReportController {
 private final DebtReportService service;
 @GetMapping("/export")
 @org.springframework.transaction.annotation.Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ,timeout=30)
 public org.springframework.http.ResponseEntity<byte[]> export(@ModelAttribute("filter") DebtReportService.Filter f){var data=service.rowsForExport(f);var csv=new ReportCsv().metadata("Công nợ hiện tại - toàn bộ bộ lọc",f.branchId(),f.allAssigned(),f.courseId()).row("Ngày nghiệp vụ",java.time.LocalDate.now(BusinessTime.ZONE)).row("Loại",f.view()).row("Nhóm tuổi nợ",f.aging()==null?"Tất cả":f.aging()).row("Đơn vị","VND").row("Số dòng",data.totalElements()).row().row("Học phí","Học viên ID","Học viên","Lớp ID","Lớp","Khóa ID","Khóa","Chi nhánh","Hạn đóng","Tuổi nợ","Phải đóng","Thu ròng chứng từ","Đã đóng trên học phí","Còn nợ","Dư có","Cần đối soát");for(var e:data.content())csv.row(e.id(),e.studentId(),e.studentName(),e.classId(),e.className(),e.courseId(),e.courseName(),e.branchId(),e.dueDate(),e.aging(),e.charged(),e.paid(),e.cachedPaid(),e.debt(),e.credit(),e.mismatch()?"Có":"Không");return csv.response("cong-no-toan-bo.csv");}
 @ModelAttribute("filter") public DebtReportService.Filter filter(@RequestParam(required=false) Long branchId,@RequestParam(defaultValue="false") boolean allAssigned,@RequestParam(required=false) Long courseId,@RequestParam(defaultValue="ALL") DebtReportService.View view,@RequestParam(required=false) String aging){return new DebtReportService.Filter(branchId,allAssigned,courseId,view,aging);}
 @GetMapping public DebtReportService.Report report(@ModelAttribute("filter") DebtReportService.Filter f){return service.report(f);}
 @GetMapping("/bills") public PageResponse<DebtReportService.Row> bills(@ModelAttribute("filter") DebtReportService.Filter f,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.rows(f,page,size);}
}
