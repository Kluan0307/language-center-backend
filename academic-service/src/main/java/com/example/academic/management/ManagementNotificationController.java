package com.example.academic.management;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import java.time.LocalDateTime;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/v1/academic/management")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','STAFF','TEACHER')")
public class ManagementNotificationController {
 private final ManagementWorkService work;private final ManagementInboxService inbox;
 @GetMapping("/work-summary") public ManagementWorkService.Summary summary(@RequestParam(required=false) Long branchId,@RequestParam(defaultValue="false") boolean allAssigned){return work.summary(branchId,allAssigned);}
 @GetMapping("/work-items") public ManagementWorkService.Items items(@RequestParam String key,@RequestParam(required=false) Long branchId,@RequestParam(defaultValue="false") boolean allAssigned,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return work.items(key,branchId,allAssigned,page,size);}
 @GetMapping("/notifications") public ManagementInboxService.Inbox list(@RequestParam(required=false) Long branchId,@RequestParam(defaultValue="false") boolean allAssigned,@RequestParam(defaultValue="false") boolean unreadOnly,@RequestParam(defaultValue="false") boolean actionableOnly,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return inbox.list(branchId,allAssigned,unreadOnly,actionableOnly,page,size);}
 @PutMapping("/notifications/{id}/read") public void read(@PathVariable String id,@RequestParam(required=false) Long branchId,@RequestParam(defaultValue="false") boolean allAssigned){inbox.read(id,branchId,allAssigned);}
 public record MarkAll(@NotNull LocalDateTime observedAt){}
 @PutMapping("/notifications/read-all") public void readAll(@RequestParam(required=false) Long branchId,@RequestParam(defaultValue="false") boolean allAssigned,@Valid @RequestBody MarkAll request){inbox.readAll(branchId,allAssigned,request.observedAt());}
}
