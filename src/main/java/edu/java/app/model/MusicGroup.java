package edu.java.app.model;

import java.util.ArrayList;
import java.util.List;

public class MusicGroup {
    private long id;
    private String name;
    private int rating;
    private String hit;
    private int year;
    private String leader;
    private final List<GroupMember> members = new ArrayList<>();
    private final List<TourEvent> tours = new ArrayList<>();
    private final List<Song> repertoire = new ArrayList<>();

    public MusicGroup(long id, String name, int rating, String hit, int year, String leader) {
        this.id=id; this.name=name; this.rating=rating; this.hit=hit; this.year=year; this.leader=leader;
    }
    public long getId(){return id;} public void setId(long v){id=v;}
    public String getName(){return name;} public void setName(String v){name=v;}
    public int getRating(){return rating;} public void setRating(int v){rating=v;}
    public String getHit(){return hit;} public void setHit(String v){hit=v;}
    public int getYear(){return year;} public void setYear(int v){year=v;}
    public String getLeader(){return leader;} public void setLeader(String v){leader=v;}
    public List<GroupMember> getMembers(){return members;}
    public List<TourEvent> getTours(){return tours;}
    public List<Song> getRepertoire(){return repertoire;}
}
