package com.example.academic.stats;

import com.example.academic.common.ApiException;
import java.time.*;
import java.time.temporal.*;

/** Inclusive local business dates; JDBC queries use [from, to + 1 day). */
public final class ReportPeriod {
 private ReportPeriod(){}
 public enum Kind { DAY,WEEK,MONTH,QUARTER,YEAR,CUSTOM }
 public enum Compare { NONE,PREVIOUS,YEAR,CUSTOM }
 public record Window(LocalDate from,LocalDate to,LocalDate calendarEnd,boolean partial){}
 public record Selection(Kind period,Window current,Compare comparison,Window previous){}
 private static void check(LocalDate from,LocalDate to){if(from==null||to==null||from.isAfter(to)||from.getYear()<1900||to.getYear()>2200||ChronoUnit.DAYS.between(from,to)>3660)throw ApiException.bad("Khoảng báo cáo không hợp lệ hoặc vượt 10 năm");}
 public static Selection resolve(Kind kind,LocalDate anchor,LocalDate from,LocalDate to,Compare compare,LocalDate compareFrom,LocalDate compareTo,LocalDate today){
  LocalDate a=anchor==null?today:anchor,start,end;
  if(kind==Kind.CUSTOM){check(from,to);start=from;end=to;}else{
   if(from!=null||to!=null)throw ApiException.bad("Khoảng tự chọn chỉ dùng với CUSTOM");
   start=switch(kind){case DAY->a;case WEEK->a.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));case MONTH->a.withDayOfMonth(1);case QUARTER->LocalDate.of(a.getYear(),((a.getMonthValue()-1)/3)*3+1,1);case YEAR->a.withDayOfYear(1);default->throw ApiException.bad("Kỳ không hợp lệ");};
   end=switch(kind){case DAY->start;case WEEK->start.plusDays(6);case MONTH->start.plusMonths(1).minusDays(1);case QUARTER->start.plusMonths(3).minusDays(1);case YEAR->start.plusYears(1).minusDays(1);default->start;};
  }
  if(start.isAfter(today)||end.isAfter(today)&&kind==Kind.CUSTOM)throw ApiException.bad("Không lấy số liệu tương lai");
  LocalDate actualEnd=end.isAfter(today)?today:end;check(start,actualEnd);Window current=new Window(start,actualEnd,end,actualEnd.isBefore(end));Window previous=null;
  if(compare==Compare.CUSTOM){check(compareFrom,compareTo);if(compareTo.isAfter(today))throw ApiException.bad("Kỳ so sánh nằm trong tương lai");previous=new Window(compareFrom,compareTo,compareTo,false);}
  else if(compare!=Compare.NONE){
   LocalDate pStart,pEnd;
   if(compare==Compare.YEAR){pStart=start.minusYears(1);pEnd=actualEnd.minusYears(1);}
   else if(kind==Kind.CUSTOM){long days=ChronoUnit.DAYS.between(start,actualEnd)+1;pEnd=start.minusDays(1);pStart=start.minusDays(days);}
   else{
    pStart=switch(kind){case DAY->start.minusDays(1);case WEEK->start.minusWeeks(1);case MONTH->start.minusMonths(1);case QUARTER->start.minusMonths(3);case YEAR->start.minusYears(1);default->start;};
    LocalDate fullEnd=start.minusDays(1);pEnd=pStart.plusDays(ChronoUnit.DAYS.between(start,actualEnd));if(!current.partial())pEnd=fullEnd;else if(pEnd.isAfter(fullEnd))pEnd=fullEnd;
   }
   check(pStart,pEnd);previous=new Window(pStart,pEnd,pEnd,false);
  }
  if(compare!=Compare.CUSTOM&&(compareFrom!=null||compareTo!=null))throw ApiException.bad("Ngày so sánh chỉ dùng với CUSTOM");
  return new Selection(kind,current,compare,previous);
 }
}
