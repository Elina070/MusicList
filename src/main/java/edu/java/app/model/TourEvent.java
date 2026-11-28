package edu.java.app.model;
public class TourEvent {
    private String date; private String city; private String showTime;
    public TourEvent(String date,String city,String showTime){this.date=date;this.city=city;this.showTime=showTime;}
    public String getDate(){return date;} public String getCity(){return city;} public String getShowTime(){return showTime;}
}
