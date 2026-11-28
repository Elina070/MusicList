package edu.java.app.files;

import edu.java.app.model.MusicGroup;
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.*;
import java.nio.file.Path;
import java.util.*;

/** XML import/export for the main table. */
public class XmlFileManager {
    public static void export(Path file,List<MusicGroup> groups)throws Exception{
        Document d=DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();Element root=d.createElement("musicGroups");d.appendChild(root);
        for(MusicGroup g:groups){Element e=d.createElement("group");root.appendChild(e);put(d,e,"name",g.getName());put(d,e,"rating",String.valueOf(g.getRating()));put(d,e,"hit",g.getHit());put(d,e,"year",String.valueOf(g.getYear()));put(d,e,"leader",g.getLeader());}
        Transformer t=TransformerFactory.newInstance().newTransformer();t.setOutputProperty(OutputKeys.INDENT,"yes");t.setOutputProperty(OutputKeys.ENCODING,"UTF-8");t.transform(new DOMSource(d),new StreamResult(file.toFile()));
    }
    public static List<MusicGroup> read(Path file)throws Exception{
        List<MusicGroup> out=new ArrayList<>();Document d=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());NodeList nodes=d.getElementsByTagName("group");
        for(int i=0;i<nodes.getLength();i++){Element e=(Element)nodes.item(i);out.add(new MusicGroup(0,get(e,"name"),Integer.parseInt(get(e,"rating")),get(e,"hit"),Integer.parseInt(get(e,"year")),get(e,"leader")));}return out;
    }
    private static void put(Document d,Element parent,String tag,String value){Element e=d.createElement(tag);e.setTextContent(value==null?"":value);parent.appendChild(e);}
    private static String get(Element e,String tag){return e.getElementsByTagName(tag).item(0).getTextContent();}
}
