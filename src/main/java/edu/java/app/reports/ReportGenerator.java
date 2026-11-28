package edu.java.app.reports;
import edu.java.app.model.MusicGroup;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class ReportGenerator {
 private ReportGenerator(){}
 public static Path createHtml(String title,List<MusicGroup> groups)throws Exception{
  StringBuilder h=new StringBuilder("<!doctype html><html lang='ru'><meta charset='UTF-8'><title>Отчёт</title><style>body{font:15px Arial;margin:40px;color:#263247}h1{color:#344b78}table{border-collapse:collapse;width:100%}th,td{border:1px solid #ccd3df;padding:9px;text-align:left}th{background:#e8edf7}</style><h1>Отчёт: ");
  h.append(escape(title)).append("</h1><p>Сформировано: ").append(java.time.LocalDateTime.now()).append("</p><table><tr><th>№</th><th>Группа</th><th>Рейтинг</th><th>Хит</th><th>Год</th><th>Лидер</th></tr>");int i=1;
  for(MusicGroup g:groups)h.append("<tr><td>").append(i++).append("</td><td>").append(escape(g.getName())).append("</td><td>").append(g.getRating()).append("</td><td>").append(escape(g.getHit())).append("</td><td>").append(g.getYear()).append("</td><td>").append(escape(g.getLeader())).append("</td></tr>");
  h.append("</table></html>");Path p=Files.createTempFile("musiclist-report-",".html");Files.writeString(p,h,StandardCharsets.UTF_8);return p;
 }
 private static String escape(String s){return s==null?"":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
}
