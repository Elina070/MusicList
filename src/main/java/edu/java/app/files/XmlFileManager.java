package edu.java.app.files;

import edu.java.app.model.*;
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.*;
import java.nio.file.Path;
import java.util.*;

/** XML import/export including all group detail sections. */
public class XmlFileManager {
    public static void export(Path file, List<MusicGroup> groups) throws Exception {
        Document d=DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element root=d.createElement("musicGroups"); d.appendChild(root);
        for(MusicGroup g:groups){
            Element e=d.createElement("group"); root.appendChild(e);
            put(d,e,"name",g.getName()); put(d,e,"rating",String.valueOf(g.getRating())); put(d,e,"hit",g.getHit()); put(d,e,"year",String.valueOf(g.getYear())); put(d,e,"leader",g.getLeader());
            Element members=d.createElement("members"); e.appendChild(members);
            for(GroupMember m:g.getMembers()){Element x=d.createElement("member");members.appendChild(x);put(d,x,"fullName",m.getFullName());put(d,x,"birthDate",m.getBirthDate());put(d,x,"role",m.getRole());}
            Element tours=d.createElement("tours"); e.appendChild(tours);
            for(TourEvent t:g.getTours()){Element x=d.createElement("tour");tours.appendChild(x);put(d,x,"date",t.getDate());put(d,x,"city",t.getCity());put(d,x,"showTime",t.getShowTime());}
            Element repertoire=d.createElement("repertoire"); e.appendChild(repertoire);
            for(Song s:g.getRepertoire()){Element x=d.createElement("song");repertoire.appendChild(x);put(d,x,"title",s.getTitle());put(d,x,"playlist",s.getPlaylist());}
        }
        Transformer t=TransformerFactory.newInstance().newTransformer(); t.setOutputProperty(OutputKeys.INDENT,"yes"); t.setOutputProperty(OutputKeys.ENCODING,"UTF-8"); t.transform(new DOMSource(d),new StreamResult(file.toFile()));
    }
    public static List<MusicGroup> read(Path file) throws Exception {
        List<MusicGroup> out=new ArrayList<>(); Document d=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());
        NodeList nodes=d.getDocumentElement().getElementsByTagName("group");
        for(int i=0;i<nodes.getLength();i++){
            Element e=(Element)nodes.item(i); MusicGroup g=new MusicGroup(0,get(e,"name"),Integer.parseInt(get(e,"rating")),get(e,"hit"),Integer.parseInt(get(e,"year")),get(e,"leader"));
            NodeList ms=e.getElementsByTagName("member"); for(int j=0;j<ms.getLength();j++){Element x=(Element)ms.item(j);g.getMembers().add(new GroupMember(get(x,"fullName"),get(x,"birthDate"),get(x,"role")));}
            NodeList ts=e.getElementsByTagName("tour"); for(int j=0;j<ts.getLength();j++){Element x=(Element)ts.item(j);g.getTours().add(new TourEvent(get(x,"date"),get(x,"city"),get(x,"showTime")));}
            NodeList ss=e.getElementsByTagName("song"); for(int j=0;j<ss.getLength();j++){Element x=(Element)ss.item(j);g.getRepertoire().add(new Song(get(x,"title"),get(x,"playlist")));}
            out.add(g);
        } return out;
    }
    private static void put(Document d,Element parent,String tag,String value){Element e=d.createElement(tag);e.setTextContent(value==null?"":value);parent.appendChild(e);}
    private static String get(Element e,String tag){NodeList n=e.getElementsByTagName(tag);return n.getLength()==0?"":n.item(0).getTextContent();}
}
