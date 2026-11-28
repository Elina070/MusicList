package edu.java.app.files;

import edu.java.app.model.MusicGroup;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Simple semicolon-separated text import/export for the main table. */
public class TextFileManager {
    public static void export(Path file,List<MusicGroup> groups)throws Exception{
        List<String> lines=new ArrayList<>();lines.add("name;rating;hit;year;leader");
        for(MusicGroup g:groups)lines.add(String.join(";",clean(g.getName()),String.valueOf(g.getRating()),clean(g.getHit()),String.valueOf(g.getYear()),clean(g.getLeader())));
        Files.write(file,lines,StandardCharsets.UTF_8);
    }
    public static List<MusicGroup> read(Path file)throws Exception{
        List<MusicGroup> out=new ArrayList<>();List<String> lines=Files.readAllLines(file,StandardCharsets.UTF_8);
        for(int i=1;i<lines.size();i++){String[] p=lines.get(i).split(";",-1);if(p.length<5)continue;out.add(new MusicGroup(0,p[0],Integer.parseInt(p[1]),p[2],Integer.parseInt(p[3]),p[4]));}return out;
    }
    private static String clean(String s){return s==null?"":s.replace(';',',').replace('\n',' ');}
}
